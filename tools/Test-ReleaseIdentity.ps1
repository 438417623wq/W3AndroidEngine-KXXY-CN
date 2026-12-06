#Requires -Version 7.0
param([string] $GradleCommand = (Join-Path $PSScriptRoot '../gradlew.bat'))
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$output = Join-Path $root '.cache/release-identity-tests'
$null = New-Item -ItemType Directory -Path $output -Force
$probe = Join-Path $root ('core/src/IdentityProbe' + [guid]::NewGuid().ToString('N') + '.java')
$resource = Join-Path $root 'core/build/generated/engineVersion/com/etheller/warsmash/build.properties'
$utf8 = [Text.UTF8Encoding]::new($false)
function Run-Identity([string] $name, [bool] $missingGit = $false) {
    $gradleArgs = @(':core:validateReleaseIdentity', '--console=plain')
    if ($missingGit) { $gradleArgs = @(':android:preReleaseBuild', '-Pwarsmash.git=missing-warsmash-git-executable', '--console=plain') }
    & $GradleCommand @gradleArgs *> (Join-Path $output ($name + '.log'))
    if (($LASTEXITCODE -eq 0) -eq $missingGit) { throw ('Unexpected build outcome: ' + $name) }
    if (!$missingGit) { return [IO.File]::ReadAllText($resource) }
}
Push-Location $root
try {
    $baseline = Run-Identity 'baseline'
    [IO.File]::WriteAllText((Join-Path $output 'unrelated.log'), 'Only diagnostics changed', $utf8)
    if ((Run-Identity 'log-only') -ne $baseline) { throw 'Logs changed source identity' }
    [IO.File]::WriteAllText($probe, '// new build input', $utf8)
    if ((Run-Identity 'new-source') -eq $baseline) { throw 'New source did not change identity' }
    Remove-Item -LiteralPath $probe
    Run-Identity 'missing-git' $true
    if ((Run-Identity 'restored') -ne $baseline) { throw 'Restored inputs changed source identity' }
    Write-Output 'PASS: stable across logs, changes with new source, release rejects unavailable Git, restoration is reproducible.'
} finally {
    if (Test-Path -LiteralPath $probe) { Remove-Item -LiteralPath $probe }
    Pop-Location
}
