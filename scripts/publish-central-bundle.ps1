
#Requires -Version 7.0

[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Version,

    [Parameter(Mandatory = $true)]
    [string]$SigningFingerprint,

    [Parameter(Mandatory = $true)]
    [string]$ExpectedSha256,

    [string]$BundlePath = "",

    [ValidateRange(1, 60)]
    [int]$TimeoutMinutes = 20,

    [ValidateRange(5, 60)]
    [int]$PollingIntervalSeconds = 15,

    [switch]$Upload
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RootDirectory = Split-Path -Parent $PSScriptRoot

$ValidatorPath = Join-Path `
    $PSScriptRoot `
    "verify-central-bundle.ps1"

$ApiBaseUrl = "https://central.sonatype.com/api/v1/publisher"
$PortalUrl = "https://central.sonatype.com/publishing"

$DeploymentId = ""
$DeploymentState = ""
$Token = ""
$Headers = $null

if ([string]::IsNullOrWhiteSpace($BundlePath)) {
    $BundlePath = Join-Path `
        $RootDirectory `
        "build/central-bundle/roomkit-$Version.zip"
}

function Assert-Valid {
    param(
        [bool]$Condition,
        [string]$Message
    )

    if (-not $Condition) {
        throw $Message
    }
}

function Get-HttpStatusCode {
    param([System.Exception]$Exception)

    $current = $Exception
    while ($null -ne $current) {
        $responseProperty = $current.PSObject.Properties['Response']
        if ($null -ne $responseProperty -and $null -ne $responseProperty.Value) {
            $statusProperty = $responseProperty.Value.PSObject.Properties['StatusCode']
            if ($null -ne $statusProperty -and $null -ne $statusProperty.Value) {
                return [int]$statusProperty.Value
            }
        }
        $current = $current.InnerException
    }

    return 0
}

function Write-Step {
    param([string]$Message)

    Write-Host ""
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Write-GitHubOutput {
    param(
        [string]$Name,
        [string]$Value
    )

    if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_OUTPUT)) {
        Add-Content `
            -LiteralPath $env:GITHUB_OUTPUT `
            -Value "$Name=$Value" `
            -Encoding utf8
    }
}

function Write-DeploymentSummary {
    if ([string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
        return
    }

    $summary = @(
        "## RoomKit Central Portal deployment",
        "",
        "| Property | Value |",
        "| --- | --- |",
        "| Version | $Version |",
        "| Deployment ID | $DeploymentId |",
        "| Deployment state | $DeploymentState |",
        "| Publishing type | USER_MANAGED |",
        "| Bundle SHA-256 | $ExpectedSha256 |",
        "",
        "[Open Central Portal]($PortalUrl)",
        "",
        "This script does not automatically publish or drop deployments."
    )

    Add-Content `
        -LiteralPath $env:GITHUB_STEP_SUMMARY `
        -Value $summary `
        -Encoding utf8
}

try {
    Write-Step "Validate upload configuration"

    Assert-Valid (
        $Version -cmatch '^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(-rc(0[1-9]|[1-9][0-9]))?$'
    ) "Invalid RoomKit release version: $Version"

    $SigningFingerprint = (
        $SigningFingerprint -replace '\s', ''
    ).ToUpperInvariant()

    Assert-Valid (
        $SigningFingerprint -cmatch '^[A-F0-9]{40}$'
    ) "Invalid signing fingerprint."

    $ExpectedSha256 = $ExpectedSha256.Trim().ToLowerInvariant()

    Assert-Valid (
        $ExpectedSha256 -cmatch '^[a-f0-9]{64}$'
    ) "Invalid expected SHA-256."

    Assert-Valid (
        Test-Path -LiteralPath $ValidatorPath -PathType Leaf
    ) "Publication bundle validator not found."

    Assert-Valid (
        Test-Path -LiteralPath $BundlePath -PathType Leaf
    ) "Publication bundle not found: $BundlePath"

    $BundlePath = (
        Resolve-Path -LiteralPath $BundlePath
    ).Path

    $bundle = Get-Item -LiteralPath $BundlePath

    Assert-Valid ($bundle.Length -gt 0) `
        "Publication bundle is empty."

    Assert-Valid ($bundle.Length -le 1GB) `
        "Publication bundle exceeds the configured size limit."

    $expectedFileName = "roomkit-$Version.zip"

    Assert-Valid ($bundle.Name -ceq $expectedFileName) `
        "Unexpected publication bundle filename."

    Write-Host "Version: $Version"
    Write-Host "Bundle: $BundlePath"
    Write-Host "Expected SHA-256: $ExpectedSha256"
    Write-Host "Publishing type: USER_MANAGED"

    Write-Step "Verify publication bundle integrity"

    $actualSha256 = (
        Get-FileHash `
            -LiteralPath $BundlePath `
            -Algorithm SHA256
    ).Hash.ToLowerInvariant()

    Assert-Valid ($actualSha256 -ceq $ExpectedSha256) `
        "Publication bundle SHA-256 mismatch."

    Write-Host "PASS: Bundle SHA-256" `
        -ForegroundColor Green

    Write-Step "Revalidate signed publication bundle"

    & $ValidatorPath `
        -Version $Version `
        -SigningFingerprint $SigningFingerprint `
        -BundlePath $BundlePath

    $actualSha256 = (
        Get-FileHash `
            -LiteralPath $BundlePath `
            -Algorithm SHA256
    ).Hash.ToLowerInvariant()

    Assert-Valid ($actualSha256 -ceq $ExpectedSha256) `
        "Publication bundle changed during validation."

    if (-not $Upload) {
        Write-Host ""
        Write-Host "CENTRAL PORTAL UPLOAD PREFLIGHT PASSED" `
            -ForegroundColor Green

        Write-Host "No network requests were performed."
        Write-Host "No deployment was created."

        return
    }

    Write-Step "Prepare Central Portal authentication"

    $username = $env:MAVEN_CENTRAL_USERNAME
    $password = $env:MAVEN_CENTRAL_PASSWORD

    Assert-Valid (
        -not [string]::IsNullOrWhiteSpace($username)
    ) "MAVEN_CENTRAL_USERNAME is missing."

    Assert-Valid (
        -not [string]::IsNullOrWhiteSpace($password)
    ) "MAVEN_CENTRAL_PASSWORD is missing."

    $credentialBytes = [System.Text.Encoding]::UTF8.GetBytes(
        "${username}:${password}"
    )

    try {
        $Token = [Convert]::ToBase64String(
            $credentialBytes
        )
    }
    finally {
        [Array]::Clear(
            $credentialBytes,
            0,
            $credentialBytes.Length
        )
    }

    if ($env:GITHUB_ACTIONS -eq "true") {
        Write-Host "::add-mask::$Token"
    }

    $Headers = @{
        Authorization = "Bearer $Token"
    }

    $username = $null
    $password = $null

    Write-Step "Upload publication bundle"

    $deploymentName = [Uri]::EscapeDataString(
        "RoomKit $Version"
    )

    $uploadUrl = (
        "$ApiBaseUrl/upload" +
        "?name=$deploymentName" +
        "&publishingType=USER_MANAGED"
    )

    Write-Host "Uploading bundle to Central Portal."
    Write-Host "Automatic publication is disabled."

    try {
        $uploadResponse = Invoke-WebRequest `
            -Uri $uploadUrl `
            -Method Post `
            -Headers $Headers `
            -Form @{
                bundle = $bundle
            } `
            -TimeoutSec 300 `
            -MaximumRedirection 0 `
            -MaximumRetryCount 0 `
            -ErrorAction Stop
    }
    catch {
        $httpStatus = Get-HttpStatusCode -Exception $_.Exception
        if ($httpStatus -eq 0) {
            $httpStatus = "unavailable"
        }

        throw (
            "Central Portal upload failed. " +
            "HTTP status: $httpStatus. " +
            "Inspect Central Portal before retrying; " +
            "the server may already have accepted the bundle."
        )
    }

    Assert-Valid ($uploadResponse.StatusCode -eq 201) `
        "Unexpected Central Portal upload response status."

    $responseText = (
        [string]$uploadResponse.Content
    ).Trim()

    $parsedId = [Guid]::Empty

    Assert-Valid (
        [Guid]::TryParseExact(
            $responseText,
            "D",
            [ref]$parsedId
        )
    ) (
        "Central Portal returned an invalid deployment ID. " +
        "Inspect the portal before retrying."
    )

    $DeploymentId = $parsedId.ToString("D")
    $DeploymentState = "UPLOADED"

    Write-Host "Deployment ID: $DeploymentId" `
        -ForegroundColor Green

    Write-GitHubOutput `
        -Name "deployment_id" `
        -Value $DeploymentId

    Write-Step "Wait for Central Portal validation"

    $statusUrl = "$ApiBaseUrl/status?id=$DeploymentId"

    $timer = [System.Diagnostics.Stopwatch]::StartNew()

    $timeoutSeconds = $TimeoutMinutes * 60

    while ($timer.Elapsed.TotalSeconds -lt $timeoutSeconds) {
        $remainingSeconds = [int][Math]::Ceiling(
            $timeoutSeconds - $timer.Elapsed.TotalSeconds
        )

        $requestTimeout = [Math]::Max(
            1,
            [Math]::Min(60, $remainingSeconds)
        )

        try {
            $statusResponse = Invoke-RestMethod `
                -Uri $statusUrl `
                -Method Post `
                -Headers $Headers `
                -TimeoutSec $requestTimeout `
                -MaximumRedirection 0 `
                -MaximumRetryCount 0 `
                -ErrorAction Stop
        }
        catch {
            $httpStatus = Get-HttpStatusCode -Exception $_.Exception

            if (
                $httpStatus -eq 0 -or
                $httpStatus -eq 408 -or
                $httpStatus -eq 429 -or
                $httpStatus -ge 500
            ) {
                Write-Warning (
                    "Temporary status request failure. " +
                    "HTTP status: $httpStatus."
                )

                $remainingSeconds = [int][Math]::Floor(
                    $timeoutSeconds - $timer.Elapsed.TotalSeconds
                )

                if ($remainingSeconds -gt 0) {
                    Start-Sleep -Seconds (
                        [Math]::Min(
                            $PollingIntervalSeconds,
                            $remainingSeconds
                        )
                    )
                }

                continue
            }

            throw (
                "Central Portal status request failed. " +
                "HTTP status: $httpStatus."
            )
        }

        Assert-Valid (
            [string]$statusResponse.deploymentId -eq $DeploymentId
        ) "Unexpected deployment ID in status response."

        $DeploymentState = [string](
            $statusResponse.deploymentState
        )

        Write-Host (
            "Deployment state: $DeploymentState " +
            "($([int]$timer.Elapsed.TotalSeconds)s elapsed)"
        )

        switch -CaseSensitive ($DeploymentState) {
            "PENDING" {
                # Continue polling.
            }

            "VALIDATING" {
                # Continue polling.
            }

            "VALIDATED" {
                Write-GitHubOutput `
                    -Name "deployment_state" `
                    -Value $DeploymentState

                Write-Host ""
                Write-Host "========================================" `
                    -ForegroundColor Green
                Write-Host "ROOMKIT CENTRAL PORTAL VALIDATION PASSED" `
                    -ForegroundColor Green
                Write-Host "========================================" `
                    -ForegroundColor Green

                Write-Host "Version: $Version"
                Write-Host "Deployment ID: $DeploymentId"
                Write-Host "Deployment state: VALIDATED"
                Write-Host "Publication requires manual approval."
                Write-Host "Central Portal: $PortalUrl"

                return
            }

            "FAILED" {
                throw (
                    "Central Portal rejected the deployment. " +
                    "Inspect Validation Results in Central Portal."
                )
            }

            "PUBLISHING" {
                throw (
                    "Unexpected PUBLISHING state. " +
                    "This workflow does not authorize publication."
                )
            }

            "PUBLISHED" {
                throw (
                    "Unexpected PUBLISHED state. " +
                    "Inspect the deployment in Central Portal."
                )
            }

            default {
                throw "Unexpected deployment state."
            }
        }

        $remainingSeconds = [int][Math]::Floor(
            $timeoutSeconds - $timer.Elapsed.TotalSeconds
        )

        if ($remainingSeconds -gt 0) {
            Start-Sleep -Seconds (
                [Math]::Min(
                    $PollingIntervalSeconds,
                    $remainingSeconds
                )
            )
        }
    }

    throw (
        "Timed out waiting for Central Portal validation. " +
        "The deployment has been retained."
    )
}
catch {
    Write-Host ""
    Write-Host "ROOMKIT CENTRAL PORTAL OPERATION FAILED" `
        -ForegroundColor Red

    if (-not [string]::IsNullOrWhiteSpace($DeploymentId)) {
        Write-Host "Deployment ID: $DeploymentId"
        Write-Host "Last deployment state: $DeploymentState"
        Write-Host "Inspect deployment: $PortalUrl"
    }

    throw
}
finally {
    $Token = $null
    $Headers = $null

    if (-not [string]::IsNullOrWhiteSpace($DeploymentId)) {
        Write-DeploymentSummary
    }
}
