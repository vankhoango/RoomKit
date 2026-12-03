
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Version,

    [Parameter(Mandatory = $true)]
    [string]$SigningFingerprint,

    [string]$BundlePath = ""
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

Add-Type -AssemblyName System.IO.Compression.FileSystem

$RootDirectory = Split-Path -Parent $PSScriptRoot

$ValidatorPath = Join-Path `
    $PSScriptRoot `
    "verify-central-bundle.ps1"

if ([string]::IsNullOrWhiteSpace($BundlePath)) {
    $BundlePath = Join-Path `
        $RootDirectory `
        "build/central-bundle/roomkit-$Version.zip"
}

$SigningFingerprint = (
    $SigningFingerprint -replace '\s', ''
).ToUpperInvariant()

if ($SigningFingerprint -notmatch '^[A-F0-9]{40}$') {
    throw "A full 40-character GPG fingerprint is required."
}

if (-not (Test-Path -LiteralPath $ValidatorPath -PathType Leaf)) {
    throw "Validator not found: $ValidatorPath"
}

if (-not (Test-Path -LiteralPath $BundlePath -PathType Leaf)) {
    throw "Bundle not found: $BundlePath"
}

$BundlePath = (Resolve-Path -LiteralPath $BundlePath).Path

$OriginalHash = (
    Get-FileHash -LiteralPath $BundlePath -Algorithm SHA256
).Hash

$TempDirectory = Join-Path `
    ([System.IO.Path]::GetTempPath()) `
    ("roomkit-central-tests-" + [Guid]::NewGuid().ToString("N"))

$RuntimePrefix = (
    "net/khoango/roomkit/roomkit-runtime/" +
    "$Version/roomkit-runtime-$Version"
)

$RuntimeJar = "$RuntimePrefix.jar"

$Results = [System.Collections.Generic.List[object]]::new()

function Invoke-Validation {
    param(
        [string]$Path,
        [string]$TestVersion,
        [string]$Fingerprint
    )

    try {
        & $ValidatorPath `
            -Version $TestVersion `
            -SigningFingerprint $Fingerprint `
            -BundlePath $Path

        return [PSCustomObject]@{
            Passed = $true
            Message = ""
        }
    }
    catch {
        return [PSCustomObject]@{
            Passed = $false
            Message = $_.Exception.Message
        }
    }
}

function Invoke-TestCase {
    param(
        [string]$Id,
        [string]$Name,
        [string]$Path,
        [bool]$ExpectedSuccess,
        [string]$ExpectedError = "",
        [string]$TestVersion = $Version,
        [string]$Fingerprint = $SigningFingerprint
    )

    Write-Host ""
    Write-Host "========================================"
    Write-Host "$Id - $Name" -ForegroundColor Cyan
    Write-Host "========================================"

    $result = Invoke-Validation `
        -Path $Path `
        -TestVersion $TestVersion `
        -Fingerprint $Fingerprint

    $passed = $result.Passed -eq $ExpectedSuccess

    if (
        $passed -and
        -not $ExpectedSuccess -and
        -not [string]::IsNullOrWhiteSpace($ExpectedError)
    ) {
        $passed = $result.Message.Contains($ExpectedError)
    }

    if ($passed) {
        Write-Host "TEST PASSED: $Id" -ForegroundColor Green

        if (-not $ExpectedSuccess) {
            Write-Host "Expected rejection: $($result.Message)"
        }
    }
    else {
        Write-Host "TEST FAILED: $Id" -ForegroundColor Red
        Write-Host "Expected success: $ExpectedSuccess"
        Write-Host "Expected error: $ExpectedError"
        Write-Host "Actual success: $($result.Passed)"
        Write-Host "Actual error: $($result.Message)"
    }

    $Results.Add(
        [PSCustomObject]@{
            Id = $Id
            Test = $Name
            Passed = $passed
        }
    )
}

function New-TestBundle {
    param(
        [string]$Name,
        [scriptblock]$Mutation
    )

    $path = Join-Path $TempDirectory "$Name.zip"

    Copy-Item `
        -LiteralPath $BundlePath `
        -Destination $path

    $archive = [System.IO.Compression.ZipFile]::Open(
        $path,
        [System.IO.Compression.ZipArchiveMode]::Update
    )

    try {
        & $Mutation $archive
    }
    finally {
        $archive.Dispose()
    }

    return $path
}

function Remove-ZipEntry {
    param(
        $Archive,
        [string]$Name
    )

    $entry = $Archive.GetEntry($Name)

    if ($null -eq $entry) {
        throw "Test fixture entry not found: $Name"
    }

    $entry.Delete()
}

function Set-ZipEntryBytes {
    param(
        $Archive,
        [string]$Name,
        [byte[]]$Bytes
    )

    $existing = $Archive.GetEntry($Name)

    if ($null -ne $existing) {
        $existing.Delete()
    }

    $entry = $Archive.CreateEntry($Name)
    $stream = $entry.Open()

    try {
        $stream.Write($Bytes, 0, $Bytes.Length)
    }
    finally {
        $stream.Dispose()
    }
}

function Set-ZipEntryText {
    param(
        $Archive,
        [string]$Name,
        [string]$Text
    )

    $bytes = [System.Text.Encoding]::UTF8.GetBytes($Text)

    Set-ZipEntryBytes $Archive $Name $bytes
}

function Get-ZipEntryBytes {
    param(
        $Archive,
        [string]$Name
    )

    $entry = $Archive.GetEntry($Name)

    if ($null -eq $entry) {
        throw "Test fixture entry not found: $Name"
    }

    $stream = $entry.Open()
    $memory = [System.IO.MemoryStream]::new()

    try {
        $stream.CopyTo($memory)

        return ,($memory.ToArray())
    }
    finally {
        $stream.Dispose()
        $memory.Dispose()
    }
}

function Update-ExistingChecksums {
    param(
        $Archive,
        [string]$Name,
        [byte[]]$Bytes
    )

    foreach ($algorithm in @(
        "md5",
        "sha1",
        "sha256",
        "sha512"
    )) {
        $checksumName = "$Name.$algorithm"

        if ($null -eq $Archive.GetEntry($checksumName)) {
            continue
        }

        $hasher = switch ($algorithm) {
            "md5" {
                [System.Security.Cryptography.MD5]::Create()
            }
            "sha1" {
                [System.Security.Cryptography.SHA1]::Create()
            }
            "sha256" {
                [System.Security.Cryptography.SHA256]::Create()
            }
            "sha512" {
                [System.Security.Cryptography.SHA512]::Create()
            }
        }

        try {
            $hashBytes = $hasher.ComputeHash($Bytes)

            $hash = (
                [System.BitConverter]::ToString($hashBytes)
            ).Replace("-", "").ToLowerInvariant()

            Set-ZipEntryText `
                $Archive `
                $checksumName `
                $hash
        }
        finally {
            $hasher.Dispose()
        }
    }
}

try {
    New-Item `
        -ItemType Directory `
        -Path $TempDirectory `
        -Force | Out-Null

    Write-Host "ROOMKIT CENTRAL BUNDLE VALIDATION TESTS"
    Write-Host "Version: $Version"
    Write-Host "Original bundle: $BundlePath"
    Write-Host "Temporary directory: $TempDirectory"

    # T01: Valid signed bundle.

    Invoke-TestCase `
        -Id "T01" `
        -Name "Valid signed bundle" `
        -Path $BundlePath `
        -ExpectedSuccess $true

    if (-not $Results[0].Passed) {
        throw (
            "The valid bundle failed validation. " +
            "Negative tests cannot proceed reliably."
        )
    }

    # T02: Missing bundle.

    Invoke-TestCase `
        -Id "T02" `
        -Name "Missing bundle" `
        -Path (Join-Path $TempDirectory "missing.zip") `
        -ExpectedSuccess $false `
        -ExpectedError "Publication bundle not found"

    # T03: SNAPSHOT version.

    Invoke-TestCase `
        -Id "T03" `
        -Name "SNAPSHOT version" `
        -Path $BundlePath `
        -ExpectedSuccess $false `
        -ExpectedError "SNAPSHOT bundles are not allowed" `
        -TestVersion "1.0.0-SNAPSHOT"

    # T04: Missing artifact.

    $path = New-TestBundle "missing-artifact" {
        param($archive)

        Remove-ZipEntry $archive $RuntimeJar
    }

    Invoke-TestCase `
        -Id "T04" `
        -Name "Missing artifact" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "Missing required ZIP entry"

    # T05: Missing signature.

    $path = New-TestBundle "missing-signature" {
        param($archive)

        Remove-ZipEntry $archive "$RuntimeJar.asc"
    }

    Invoke-TestCase `
        -Id "T05" `
        -Name "Missing signature" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "Missing required ZIP entry"

    # T06: Missing required checksum.

    $path = New-TestBundle "missing-checksum" {
        param($archive)

        Remove-ZipEntry $archive "$RuntimeJar.sha1"
    }

    Invoke-TestCase `
        -Id "T06" `
        -Name "Missing checksum" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "Missing required ZIP entry"

    # T07: Unexpected file.

    $path = New-TestBundle "unexpected-file" {
        param($archive)

        Set-ZipEntryText `
            $archive `
            "unexpected.txt" `
            "Unexpected publication content."
    }

    Invoke-TestCase `
        -Id "T07" `
        -Name "Unexpected file" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "Unexpected ZIP entry"

    # T08: Unexpected directory.

    $path = New-TestBundle "unexpected-directory" {
        param($archive)

        [void]$archive.CreateEntry("unexpected/")
    }

    Invoke-TestCase `
        -Id "T08" `
        -Name "Unexpected directory" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "Unexpected ZIP directory"

    # T09: Corrupted artifact.

    $path = New-TestBundle "corrupted-artifact" {
        param($archive)

        $bytes = Get-ZipEntryBytes `
            $archive `
            $RuntimeJar

        $bytes[0] = [byte]($bytes[0] -bxor 1)

        Set-ZipEntryBytes `
            $archive `
            $RuntimeJar `
            $bytes
    }

    Invoke-TestCase `
        -Id "T09" `
        -Name "Corrupted artifact" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "md5 checksum"

    # T10: Corrupted signature.
    # Refresh signature checksums so that GPG verification,
    # rather than checksum validation, detects the corruption.

    $path = New-TestBundle "corrupted-signature" {
        param($archive)

        $signatureName = "$RuntimeJar.asc"

        $bytes = [System.Text.Encoding]::UTF8.GetBytes(
            "Invalid GPG signature."
        )

        Set-ZipEntryBytes `
            $archive `
            $signatureName `
            $bytes

        Update-ExistingChecksums `
            $archive `
            $signatureName `
            $bytes
    }

    Invoke-TestCase `
        -Id "T10" `
        -Name "Corrupted signature" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "GPG signature verification failed"

    # T11: Incorrect signing fingerprint.

    $wrongFingerprint = "0" * 40

    if ($wrongFingerprint -eq $SigningFingerprint) {
        $wrongFingerprint = "F" * 40
    }

    Invoke-TestCase `
        -Id "T11" `
        -Name "Incorrect signing fingerprint" `
        -Path $BundlePath `
        -ExpectedSuccess $false `
        -ExpectedError "Unexpected signing key" `
        -Fingerprint $wrongFingerprint

    # T12: Duplicate ZIP entry.

    $path = New-TestBundle "duplicate-entry" {
        param($archive)

        $entry = $archive.CreateEntry($RuntimeJar)
        $stream = $entry.Open()

        try {
            $stream.WriteByte(1)
        }
        finally {
            $stream.Dispose()
        }
    }

    Invoke-TestCase `
        -Id "T12" `
        -Name "Duplicate ZIP entry" `
        -Path $path `
        -ExpectedSuccess $false `
        -ExpectedError "Duplicate ZIP entry"

    # Verify that the original publication bundle is unchanged.

    $currentHash = (
        Get-FileHash `
            -LiteralPath $BundlePath `
            -Algorithm SHA256
    ).Hash

    if ($currentHash -cne $OriginalHash) {
        throw "The original publication bundle was modified."
    }

    Write-Host ""
    Write-Host "Original bundle integrity: PASS" `
        -ForegroundColor Green

    Write-Host ""
    Write-Host "TEST SUMMARY" -ForegroundColor Cyan

    $Results | Format-Table -AutoSize | Out-Host

    $passedCount = @(
        $Results | Where-Object { $_.Passed }
    ).Count

    $failedCount = $Results.Count - $passedCount

    Write-Host "Total: $($Results.Count)"
    Write-Host "Passed: $passedCount"
    Write-Host "Failed: $failedCount"

    if ($Results.Count -ne 12 -or $failedCount -ne 0) {
        throw "Central bundle validation tests failed."
    }

    Write-Host ""
    Write-Host "========================================" `
        -ForegroundColor Green
    Write-Host "ROOMKIT CENTRAL BUNDLE TESTS PASSED" `
        -ForegroundColor Green
    Write-Host "========================================" `
        -ForegroundColor Green
}
catch {
    Write-Host ""
    Write-Host "ROOMKIT CENTRAL BUNDLE TESTS FAILED" `
        -ForegroundColor Red

    throw
}
finally {
    if (Test-Path -LiteralPath $TempDirectory) {
        Remove-Item `
            -LiteralPath $TempDirectory `
            -Recurse `
            -Force
    }
}
