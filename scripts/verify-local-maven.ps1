param(
    [string]$Version = '1.0.0-SNAPSHOT'
)

$ErrorActionPreference = 'Stop'

Set-Location (Join-Path $PSScriptRoot '..')

function Assert-Valid($Condition, [string]$Message) {
    if (!$Condition) {
        throw $Message
    }
}

$repo = Join-Path (Get-Location) 'build/roomkit-repository'
$group = 'net.khoango.roomkit'

# Use an empty publication directory so stale artifacts
# cannot satisfy checks.
if (Test-Path -LiteralPath $repo) {
    Remove-Item -LiteralPath $repo -Recurse -Force
}

# Cross-platform Gradle invocation.
$gradleArgs = @(
    ':roomkit-runtime:publishMavenJavaPublicationToRoomkitLocalRepository'
    ':roomkit-compiler:publishMavenJavaPublicationToRoomkitLocalRepository'
    '--no-build-cache'
    '--console=plain'
)

if ($env:OS -eq 'Windows_NT') {
    Write-Host 'Running Gradle on Windows...'
    & ./gradlew.bat @gradleArgs
} else {
    Write-Host 'Running Gradle on Unix...'
    & bash ./gradlew @gradleArgs
}

if ($LASTEXITCODE -ne 0) {
    throw 'Local publication failed.'
}

Add-Type -AssemblyName System.IO.Compression.FileSystem

function Check-Jar($File, $Entries, [switch]$Provider) {
    $zip = [IO.Compression.ZipFile]::OpenRead($File.FullName)

    try {
        foreach ($entry in $Entries) {
            Assert-Valid `
                ($null -ne $zip.GetEntry($entry)) `
                "Missing $entry in $($File.Name)"
        }

        if ($Provider) {
            $service = $zip.GetEntry(
                'META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider'
            )

            $reader = New-Object IO.StreamReader($service.Open())

            try {
                $name = $reader.ReadToEnd().Trim()
            } finally {
                $reader.Dispose()
            }

            Assert-Valid `
                ($name -ceq 'net.khoango.roomkit.compiler.RoomKitProcessorProvider') `
                'Incorrect KSP provider'
        }
    } finally {
        $zip.Dispose()
    }
}

foreach ($artifact in @('roomkit-runtime', 'roomkit-compiler')) {
    $dir = Join-Path $repo "net/khoango/roomkit/$artifact/$Version"

    Assert-Valid (Test-Path $dir) "Missing $dir"

    $files = @(Get-ChildItem -LiteralPath $dir -File)

    $pom = @(
        $files | Where-Object Extension -eq '.pom'
    )

    $module = @(
        $files | Where-Object Extension -eq '.module'
    )

    $binary = @(
        $files | Where-Object {
            $_.Extension -eq '.jar' -and
            $_.Name -notmatch '-(sources|javadoc)\.jar$'
        }
    )

    Assert-Valid `
        ($pom.Count -eq 1 -and
         $module.Count -eq 1 -and
         $binary.Count -eq 1) `
        "Missing or ambiguous publication files for $artifact"

    $base = $binary[0].BaseName

    foreach ($suffix in @(
        '-sources.jar',
        '-javadoc.jar',
        '.pom',
        '.module'
    )) {
        Assert-Valid `
            (Test-Path (Join-Path $dir ($base + $suffix))) `
            "Missing $base$suffix"
    }

    # Verify Maven POM metadata.
    [xml]$p = Get-Content -LiteralPath $pom[0].FullName -Raw

    Assert-Valid `
        ($p.project.groupId -eq $group -and
         $p.project.artifactId -eq $artifact -and
         $p.project.version -eq $Version) `
        "Incorrect POM identity: $artifact"

    # Verify Gradle module metadata.
    $m = Get-Content -LiteralPath $module[0].FullName -Raw |
        ConvertFrom-Json

    Assert-Valid `
        ($m.component.group -eq $group -and
         $m.component.module -eq $artifact -and
         $m.component.version -eq $Version) `
        "Incorrect module identity: $artifact"

    $deps = @(
        $p.project.dependencies.dependency |
            Where-Object { $_ }
    )

    $md = @(
        $m.variants |
            ForEach-Object { $_.dependencies } |
            Where-Object { $_ }
    )

    # RoomKit must not impose a SQLite implementation on consumers.
    foreach ($d in $deps) {
        Assert-Valid ($d.groupId -ne 'androidx.sqlite') "Unexpected SQLite POM dependency: $($d.artifactId)"
    }
    foreach ($d in $md) {
        Assert-Valid ($d.group -ne 'androidx.sqlite') "Unexpected SQLite module dependency: $($d.module)"
    }

    # Reject unwanted dependencies and obsolete module names.
    foreach ($d in $deps) {
        Assert-Valid `
            ($d.artifactId -notmatch '^(junit|gradle-test-kit|roomkit-annotations|roomkit-processor)$') `
            "Unexpected dependency $($d.artifactId)"
    }

    foreach ($d in $md) {
        Assert-Valid `
            ($d.module -notmatch '^(junit|gradle-test-kit|roomkit-annotations|roomkit-processor)$') `
            "Unexpected module dependency $($d.module)"
    }

    if ($artifact -eq 'roomkit-compiler') {
        # Verify compiler dependency on RoomKit runtime.
        $runtimePomDeps = @(
            $deps | Where-Object {
                $_.groupId -eq $group -and
                $_.artifactId -eq 'roomkit-runtime' -and
                $_.version -eq $Version
            }
        )

        Assert-Valid `
            ($runtimePomDeps.Count -eq 1) `
            'Missing runtime POM dependency'

        $runtimeModuleDeps = @(
            $md | Where-Object {
                $_.group -eq $group -and
                $_.module -eq 'roomkit-runtime' -and
                $_.version.requires -eq $Version
            }
        )

        Assert-Valid `
            ($runtimeModuleDeps.Count -gt 0) `
            'Missing runtime module dependency'

        # Verify compiler JAR and KSP provider registration.
        Check-Jar $binary[0] @(
            'META-INF/LICENSE'
            'net/khoango/roomkit/compiler/RoomKitProcessorProvider.class'
            'META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider'
        ) -Provider

    } else {
        # Verify runtime JAR and public annotations.
        Check-Jar $binary[0] @(
            'META-INF/LICENSE'
            'net/khoango/roomkit/RoomKitDao.class'
            'net/khoango/roomkit/RoomKitDatabase.class'
            'net/khoango/roomkit/SelectAll.class'
        )
    }

    Write-Host "PASS: $group`:$artifact`:$Version"
}

Write-Host 'Local Maven publication verification passed.'