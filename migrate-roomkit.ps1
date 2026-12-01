$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
function Invoke-RoomKitGit { & git.exe @args; if ($LASTEXITCODE -ne 0) { throw "git failed: $args" } }
if (!(Test-Path settings.gradle.kts) -or !(Test-Path roomkit-annotations/src) -or !(Test-Path roomkit-processor/src)) { throw 'Run from the original RoomKit project root.' }
if ((Test-Path roomkit-runtime) -or (Test-Path roomkit-compiler)) { throw 'Destination module already exists.' }
$dirty = @(Invoke-RoomKitGit status --porcelain --untracked-files=no)
if ($dirty.Count -ne 0) { throw 'Commit tracked changes before migration.' }
$untracked = @(Invoke-RoomKitGit ls-files --others --exclude-standard -- roomkit-annotations roomkit-processor)
if ($untracked.Count -ne 0) { throw 'Commit untracked module files before migration.' }
& .\gradlew.bat --stop
if ($LASTEXITCODE -ne 0) { throw 'Could not stop Gradle.' }
# Move only tracked module contents; old ignored build output is not source.
Invoke-RoomKitGit mv roomkit-annotations roomkit-runtime
Invoke-RoomKitGit mv roomkit-processor roomkit-compiler
foreach ($sourceSet in @('main','test')) {
    $old = "roomkit-compiler/src/$sourceSet/kotlin/net/khoango/roomkit/processor"
    $new = "roomkit-compiler/src/$sourceSet/kotlin/net/khoango/roomkit/compiler"
    if (Test-Path -LiteralPath $old) { Invoke-RoomKitGit mv $old $new }
}
$utf8 = New-Object System.Text.UTF8Encoding($false)
$files = @(Invoke-RoomKitGit ls-files)
foreach ($file in $files) {
    if ($file -eq "migrate-roomkit.ps1") { continue }
    if ($file -notmatch '\.(kt|kts|java|gradle|toml|properties|md|txt|xml|yml|yaml|pro|json|ps1|sh|bat)$' -and $file -notmatch '/META-INF/services/') { continue }
    if (!(Test-Path -LiteralPath $file -PathType Leaf)) { continue }
    $path = (Resolve-Path -LiteralPath $file).Path
    $before = [IO.File]::ReadAllText($path)
    $after = $before.Replace('roomkit-annotations','roomkit-runtime').Replace('roomkit-processor','roomkit-compiler').Replace('net.khoango.roomkit.processor','net.khoango.roomkit.compiler').Replace('net/khoango/roomkit/processor','net/khoango/roomkit/compiler').Replace('net\khoango\roomkit\processor','net\khoango\roomkit\compiler')
    if ($after -cne $before) { [IO.File]::WriteAllText($path,$after,$utf8) }
}
# Do not alter public annotation package or coverage thresholds.
$service = 'roomkit-compiler/src/main/resources/META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider'
if (!(Test-Path $service) -or ((Get-Content $service -Raw).Trim() -ne 'net.khoango.roomkit.compiler.RoomKitProcessorProvider')) { throw 'Unexpected KSP provider registration; inspect before building.' }
Invoke-RoomKitGit status --short
Write-Host 'Migration applied. Review git diff HEAD and run regression tests.'
