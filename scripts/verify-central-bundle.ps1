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

$GroupId = "net.khoango.roomkit"
$GroupPath = $GroupId.Replace(".", "/")
$RepositoryUrl = "https://github.com/vankhoango/RoomKit"

$Modules = @(
    "roomkit-runtime",
    "roomkit-compiler"
)

$ArtifactSuffixes = @(
    ".jar",
    "-sources.jar",
    "-javadoc.jar",
    ".pom",
    ".module"
)

$RequiredChecksums = @(
    "md5",
    "sha1"
)

$OptionalChecksums = @(
    "sha256",
    "sha512"
)

$RootDirectory = Split-Path -Parent $PSScriptRoot

if ([string]::IsNullOrWhiteSpace($BundlePath)) {
    $BundlePath = Join-Path $RootDirectory `
        "build/central-bundle/roomkit-$Version.zip"
}

$SigningFingerprint = (
    $SigningFingerprint -replace '\s', ''
).ToUpperInvariant()

function Assert-Valid {
    param(
        [bool]$Condition,
        [string]$Message
    )

    if (-not $Condition) {
        throw $Message
    }
}

function Write-Step {
    param([string]$Message)

    Write-Host ""
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Assert-Equal {
    param(
        [string]$Actual,
        [string]$Expected,
        [string]$Description
    )

    Assert-Valid ($Actual -ceq $Expected) `
        "$Description mismatch. Expected '$Expected', found '$Actual'."
}

function Get-XmlText {
    param(
        $Node,
        [string]$XPath
    )

    $result = $Node.SelectSingleNode($XPath)

    if ($null -eq $result) {
        return ""
    }

    return $result.InnerText.Trim()
}

function Assert-DependencyAllowed {
    param(
        [string]$DependencyGroup,
        [string]$DependencyArtifact
    )

    Assert-Valid ($DependencyGroup -ne "androidx.sqlite") `
        "Unexpected SQLite dependency: $DependencyGroup`:$DependencyArtifact"

    Assert-Valid ($DependencyGroup -ne "junit") `
        "Unexpected JUnit dependency: $DependencyArtifact"

    Assert-Valid ($DependencyGroup -notlike "org.junit*") `
        "Unexpected JUnit dependency: $DependencyArtifact"

    Assert-Valid ($DependencyGroup -notlike "org.mockito*") `
        "Unexpected Mockito dependency: $DependencyArtifact"

    Assert-Valid ($DependencyArtifact -ne "gradle-test-kit") `
        "Unexpected Gradle TestKit dependency."

    Assert-Valid ($DependencyArtifact -ne "roomkit-annotations") `
        "Unexpected legacy RoomKit annotations dependency."

    Assert-Valid ($DependencyArtifact -ne "roomkit-processor") `
        "Unexpected legacy RoomKit processor dependency."
}

function Test-Pom {
    param(
        [string]$Path,
        [string]$Module
    )

    [xml]$pom = Get-Content -LiteralPath $Path -Raw

    $project = $pom.SelectSingleNode(
        "/*[local-name()='project']"
    )

    Assert-Valid ($null -ne $project) `
        "Invalid Maven POM: $Path"

    Assert-Equal `
        (Get-XmlText $project "*[local-name()='groupId']") `
        $GroupId `
        "$Module POM groupId"

    Assert-Equal `
        (Get-XmlText $project "*[local-name()='artifactId']") `
        $Module `
        "$Module POM artifactId"

    Assert-Equal `
        (Get-XmlText $project "*[local-name()='version']") `
        $Version `
        "$Module POM version"

    Assert-Equal `
        (Get-XmlText $project "*[local-name()='url']") `
        $RepositoryUrl `
        "$Module project URL"

    $requiredMetadata = @(
        "*[local-name()='name']",
        "*[local-name()='description']",
        "*[local-name()='licenses']/*[local-name()='license']/*[local-name()='name']",
        "*[local-name()='licenses']/*[local-name()='license']/*[local-name()='url']",
        "*[local-name()='developers']/*[local-name()='developer']/*[local-name()='id']",
        "*[local-name()='developers']/*[local-name()='developer']/*[local-name()='name']",
        "*[local-name()='scm']/*[local-name()='connection']",
        "*[local-name()='scm']/*[local-name()='developerConnection']",
        "*[local-name()='scm']/*[local-name()='url']"
    )

    foreach ($xpath in $requiredMetadata) {
        $value = Get-XmlText $project $xpath

        Assert-Valid (
            -not [string]::IsNullOrWhiteSpace($value)
        ) "Missing POM metadata in $Module`: $xpath"
    }

    Assert-Equal `
        (Get-XmlText $project "*[local-name()='scm']/*[local-name()='url']") `
        $RepositoryUrl `
        "$Module SCM URL"

    $dependencies = @(
        $project.SelectNodes(
            "*[local-name()='dependencies']/*[local-name()='dependency']"
        )
    )

    $runtimeDependencyFound = $false

    foreach ($dependency in $dependencies) {
        $dependencyGroup = Get-XmlText `
            $dependency "*[local-name()='groupId']"

        $dependencyArtifact = Get-XmlText `
            $dependency "*[local-name()='artifactId']"

        $dependencyVersion = Get-XmlText `
            $dependency "*[local-name()='version']"

        $dependencyScope = Get-XmlText `
            $dependency "*[local-name()='scope']"

        Assert-DependencyAllowed `
            $dependencyGroup `
            $dependencyArtifact

        Assert-Valid ($dependencyScope -ne "test") `
            "Unexpected test dependency in $Module."

        if (
            $dependencyGroup -eq $GroupId -and
            $dependencyArtifact -eq "roomkit-runtime"
        ) {
            Assert-Equal `
                $dependencyVersion `
                $Version `
                "Compiler runtime dependency version"

            $runtimeDependencyFound = $true
        }
    }

    if ($Module -eq "roomkit-compiler") {
        Assert-Valid $runtimeDependencyFound `
            "Compiler POM is missing its RoomKit runtime dependency."
    }

    if ($Module -eq "roomkit-runtime") {
        Assert-Valid (-not $runtimeDependencyFound) `
            "Runtime POM contains a self-dependency."
    }

    Write-Host "PASS: $Module POM" -ForegroundColor Green
}

function Test-ModuleMetadata {
    param(
        [string]$Path,
        [string]$Module
    )

    $metadata = Get-Content -LiteralPath $Path -Raw |
        ConvertFrom-Json

    Assert-Equal `
        $metadata.component.group `
        $GroupId `
        "$Module metadata group"

    Assert-Equal `
        $metadata.component.module `
        $Module `
        "$Module metadata module"

    Assert-Equal `
        $metadata.component.version `
        $Version `
        "$Module metadata version"

    Assert-Valid (@($metadata.variants).Count -gt 0) `
        "No Gradle variants found in $Module."

    $runtimeDependencyFound = $false

    foreach ($variant in $metadata.variants) {
        if (
            $variant.PSObject.Properties.Name `
                -notcontains "dependencies"
        ) {
            continue
        }

        foreach ($dependency in $variant.dependencies) {
            Assert-DependencyAllowed `
                $dependency.group `
                $dependency.module

            if (
                $dependency.group -eq $GroupId -and
                $dependency.module -eq "roomkit-runtime"
            ) {
                Assert-Equal `
                    $dependency.version.requires `
                    $Version `
                    "Compiler metadata runtime dependency version"

                $runtimeDependencyFound = $true
            }
        }
    }

    if ($Module -eq "roomkit-compiler") {
        Assert-Valid $runtimeDependencyFound `
            "Compiler metadata is missing its runtime dependency."
    }

    if ($Module -eq "roomkit-runtime") {
        Assert-Valid (-not $runtimeDependencyFound) `
            "Runtime metadata contains a self-dependency."
    }

    Write-Host "PASS: $Module Gradle metadata" `
        -ForegroundColor Green
}

function Test-Checksum {
    param(
        [string]$Artifact,
        [string]$Algorithm,
        [bool]$Required
    )

    $checksumPath = "$Artifact.$Algorithm"

    if (-not (Test-Path -LiteralPath $checksumPath -PathType Leaf)) {
        Assert-Valid (-not $Required) `
            "Missing required checksum: $checksumPath"

        return
    }

    $expected = (
        Get-Content -LiteralPath $checksumPath -Raw
    ).Trim().ToLowerInvariant()

    $actual = (
        Get-FileHash `
            -LiteralPath $Artifact `
            -Algorithm $Algorithm.ToUpperInvariant()
    ).Hash.ToLowerInvariant()

    Assert-Equal `
        $actual `
        $expected `
        "$Algorithm checksum for $(Split-Path -Leaf $Artifact)"
}

function Test-Signature {
    param([string]$Artifact)

    $signature = "$Artifact.asc"

    Assert-Valid (
        Test-Path -LiteralPath $signature -PathType Leaf
    ) "Missing signature: $signature"

    $gpgOutput = @(
        & gpg `
            --batch `
            --no-tty `
            --status-fd 1 `
            --verify `
            $signature `
            $Artifact
    )

    $exitCode = $LASTEXITCODE

    Assert-Valid ($exitCode -eq 0) `
        "GPG signature verification failed: $Artifact"

    $validSignatures = @(
        $gpgOutput | Where-Object {
            $_ -match '^\[GNUPG:\] VALIDSIG '
        }
    )

    Assert-Valid ($validSignatures.Count -eq 1) `
        "Expected exactly one valid signature: $Artifact"

    $fields = $validSignatures[0] -split '\s+'

    $actualFingerprint = $fields[2].ToUpperInvariant()

    $primaryFingerprint = ""

    if ($fields.Count -ge 12) {
        $primaryFingerprint = $fields[11].ToUpperInvariant()
    }

    Assert-Valid (
        $actualFingerprint -eq $SigningFingerprint -or
        $primaryFingerprint -eq $SigningFingerprint
    ) "Unexpected signing key: $actualFingerprint"

    Write-Host "PASS: Signature $(Split-Path -Leaf $Artifact)" `
        -ForegroundColor Green
}

function Test-Jar {
    param(
        [string]$Path,
        [string[]]$RequiredEntries = @()
    )

    $jar = [System.IO.Compression.ZipFile]::OpenRead($Path)

    try {
        $entries = @(
            $jar.Entries | ForEach-Object {
                $_.FullName
            }
        )

        Assert-Valid ($entries.Count -gt 0) `
            "Empty JAR: $Path"

        foreach ($entry in $RequiredEntries) {
            Assert-Valid ($entries -ccontains $entry) `
                "Missing JAR entry '$entry' in $Path"
        }
    }
    finally {
        $jar.Dispose()
    }
}

$tempDirectory = $null
$archive = $null

try {
    Write-Step "Validate release configuration"

    Assert-Valid (
        $Version -match '^[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9]+(?:[.-][A-Za-z0-9]+)*)?$'
    ) "Invalid RoomKit release version: $Version"

    Assert-Valid (
        $Version -notmatch '(?i)-SNAPSHOT$'
    ) "SNAPSHOT bundles are not allowed."

    Assert-Valid (
        $SigningFingerprint -match '^[A-F0-9]{40}$'
    ) "A full 40-character GPG fingerprint is required."

    Assert-Valid (
        $null -ne (Get-Command gpg -ErrorAction SilentlyContinue)
    ) "GPG is not installed or is unavailable on PATH."

    Assert-Valid (
        Test-Path -LiteralPath $BundlePath -PathType Leaf
    ) "Publication bundle not found: $BundlePath"

    $BundlePath = (Resolve-Path -LiteralPath $BundlePath).Path

    Write-Host "Version: $Version"
    Write-Host "Bundle: $BundlePath"
    Write-Host "Signing fingerprint: $SigningFingerprint"

    Write-Step "Validate ZIP archive structure"

    $requiredEntries = @()
    $allowedEntries = @()

    foreach ($module in $Modules) {
        $prefix = "$GroupPath/$module/$Version/$module-$Version"

        foreach ($suffix in $ArtifactSuffixes) {
            $artifact = "$prefix$suffix"

            $requiredEntries += $artifact
            $requiredEntries += "$artifact.asc"

            foreach ($algorithm in $RequiredChecksums) {
                $requiredEntries += "$artifact.$algorithm"
            }

            foreach ($algorithm in $OptionalChecksums) {
                $allowedEntries += "$artifact.$algorithm"
            }

            # Gradle may also generate signature checksums.
            foreach ($algorithm in (
                $RequiredChecksums + $OptionalChecksums
            )) {
                $allowedEntries += "$artifact.asc.$algorithm"
            }
        }
    }

    $allowedEntries += $requiredEntries

    # Allow only directories that are ancestors of expected files.
    $allowedDirectories = [System.Collections.Generic.HashSet[string]]::new(
        [System.StringComparer]::Ordinal
    )

    foreach ($path in $requiredEntries) {
        $parts = $path.Split('/')

        for ($i = 1; $i -lt $parts.Length; $i++) {
            $directory = ($parts[0..($i - 1)] -join '/') + '/'
            [void]$allowedDirectories.Add($directory)
        }
    }

    $archive = [System.IO.Compression.ZipFile]::OpenRead(
        $BundlePath
    )

    $seenEntries = [System.Collections.Generic.HashSet[string]]::new(
        [System.StringComparer]::Ordinal
    )

    foreach ($entry in $archive.Entries) {
        $name = $entry.FullName

        Assert-Valid (
            $seenEntries.Add($name)
        ) "Duplicate ZIP entry: $name"

        if ($name.EndsWith('/')) {
            Assert-Valid ($allowedDirectories.Contains($name)) `
                "Unexpected ZIP directory: $name"

            Assert-Valid ($entry.Length -eq 0) `
                "ZIP directory contains data: $name"

            continue
        }

        Assert-Valid ($allowedEntries -ccontains $name) `
            "Unexpected ZIP entry: $name"

        Assert-Valid ($entry.Length -gt 0) `
            "Empty ZIP entry: $name"
    }

    foreach ($entry in $requiredEntries) {
        Assert-Valid ($seenEntries.Contains($entry)) `
            "Missing required ZIP entry: $entry"
    }

    $archive.Dispose()
    $archive = $null

    Write-Host "PASS: ZIP archive structure" `
        -ForegroundColor Green

    Write-Step "Extract validated archive"

    $tempDirectory = Join-Path `
        ([System.IO.Path]::GetTempPath()) `
        ("roomkit-central-" + [Guid]::NewGuid().ToString("N"))

    [System.IO.Compression.ZipFile]::ExtractToDirectory(
        $BundlePath,
        $tempDirectory
    )

    $artifactCount = 0
    $signatureCount = 0

    foreach ($module in $Modules) {
        Write-Step "Validate $module"

        $moduleDirectory = Join-Path `
            $tempDirectory `
            "$GroupPath/$module/$Version"

        $artifactPrefix = Join-Path `
            $moduleDirectory `
            "$module-$Version"

        foreach ($suffix in $ArtifactSuffixes) {
            $artifact = "$artifactPrefix$suffix"

            foreach ($algorithm in $RequiredChecksums) {
                Test-Checksum $artifact $algorithm $true
            }

            foreach ($algorithm in $OptionalChecksums) {
                Test-Checksum $artifact $algorithm $false
            }

            foreach ($algorithm in (
                $RequiredChecksums + $OptionalChecksums
            )) {
                Test-Checksum "$artifact.asc" $algorithm $false
            }

            Test-Signature $artifact

            $artifactCount++
            $signatureCount++
        }

        Test-Pom "$artifactPrefix.pom" $module

        Test-ModuleMetadata "$artifactPrefix.module" $module

        $requiredJarEntries = @(
            "META-INF/LICENSE"
        )

        if ($module -eq "roomkit-runtime") {
            $requiredJarEntries += @(
                "net/khoango/roomkit/RoomKitDao.class",
                "net/khoango/roomkit/RoomKitDatabase.class",
                "net/khoango/roomkit/SelectAll.class"
            )
        }

        if ($module -eq "roomkit-compiler") {
            $requiredJarEntries += @(
                "net/khoango/roomkit/compiler/RoomKitProcessorProvider.class",
                "META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider"
            )
        }

        Test-Jar `
            "$artifactPrefix.jar" `
            $requiredJarEntries

        Test-Jar "$artifactPrefix-sources.jar"
        Test-Jar "$artifactPrefix-javadoc.jar"

        Write-Host "PASS: $module JAR contents" `
            -ForegroundColor Green
    }

    Assert-Valid ($artifactCount -eq 10) `
        "Expected 10 artifacts, found $artifactCount."

    Assert-Valid ($signatureCount -eq 10) `
        "Expected 10 signatures, found $signatureCount."

    Write-Host ""
    Write-Host "========================================" `
        -ForegroundColor Green
    Write-Host "ROOMKIT CENTRAL BUNDLE VALIDATION PASSED" `
        -ForegroundColor Green
    Write-Host "========================================" `
        -ForegroundColor Green

    Write-Host "Version: $Version"
    Write-Host "Modules: $($Modules.Count)"
    Write-Host "Artifacts verified: $artifactCount"
    Write-Host "Signatures verified: $signatureCount"
    Write-Host "Signing fingerprint: $SigningFingerprint"
    Write-Host "Bundle: $BundlePath"
}
catch {
    Write-Host ""
    Write-Host "ROOMKIT CENTRAL BUNDLE VALIDATION FAILED" `
        -ForegroundColor Red

    throw
}
finally {
    if ($null -ne $archive) {
        $archive.Dispose()
    }

    if (
        $null -ne $tempDirectory -and
        (Test-Path -LiteralPath $tempDirectory)
    ) {
        Remove-Item `
            -LiteralPath $tempDirectory `
            -Recurse `
            -Force
    }
}
