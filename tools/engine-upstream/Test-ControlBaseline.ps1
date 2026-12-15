#Requires -Version 7.0
[CmdletBinding()]
param(
    [string] $ProjectRoot = (Join-Path $PSScriptRoot '../..'),
    [string] $ManifestPath = (Join-Path $PSScriptRoot 'manifest.json')
)

$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($ProjectRoot)
$manifest = Get-Content -LiteralPath $ManifestPath -Raw | ConvertFrom-Json
if ($manifest.schemaVersion -ne 1 -or $manifest.repository -ne 'nikoltu/W3AndroidEngine') {
    throw 'Unsupported engine manifest.'
}
if ($manifest.upstreamCommit -notmatch '^[0-9a-f]{40}$' -or $manifest.controlBaseline.Count -eq 0) {
    throw 'The engine commit and reviewed control baseline must be present.'
}

Push-Location -LiteralPath $root
try {
    & git merge-base --is-ancestor $manifest.upstreamCommit HEAD
    if ($LASTEXITCODE -ne 0) {
        throw 'HEAD does not contain the recorded upstream commit, or Git could not read it.'
    }
    $problems = [Collections.Generic.List[string]]::new()
    $recorded = @{}
    foreach ($entry in $manifest.controlBaseline) {
        $path = [IO.Path]::GetFullPath((Join-Path $root $entry.path))
        if (-not $path.StartsWith($root.TrimEnd([char]92, [char]47) + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
            throw ('Path outside project: ' + $entry.path)
        }
        if ($recorded.ContainsKey($entry.path) -or $entry.gitBlob -notmatch '^[0-9a-f]{40}$') {
            throw ('Invalid or duplicate baseline entry: ' + $entry.path)
        }
        $recorded[$entry.path] = $true
        if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
            $problems.Add('Missing: ' + $entry.path)
            continue
        }
        # Apply repository line-ending rules, so CRLF checkout does not create a false alarm.
        $blob = & git hash-object -- $entry.path
        if ($LASTEXITCODE -ne 0) { throw ('Cannot hash ' + $entry.path) }
        if ($blob -ne $entry.gitBlob) { $problems.Add('Changed: ' + $entry.path) }
    }
    $current = & git ls-files --cached --others --exclude-standard -- @($manifest.controlPathspecs)
    if ($LASTEXITCODE -ne 0) { throw 'Cannot enumerate protected sources.' }
    foreach ($path in ($current | Sort-Object -Unique)) {
        if (-not $recorded.ContainsKey($path)) { $problems.Add('New: ' + $path) }
    }
    if ($problems.Count -gt 0) {
        $problems | Write-Output
        throw 'Control sources differ from the reviewed baseline. Review changes and run regressions before updating the manifest.'
    }
    Write-Output ('PASS: {0} control sources match the reviewed baseline; upstream {1} is present.' -f $recorded.Count, $manifest.upstreamCommit)
    Write-Output 'This checks source changes only. Automated tests and device verification are recorded separately.'
}
finally {
    Pop-Location
}
