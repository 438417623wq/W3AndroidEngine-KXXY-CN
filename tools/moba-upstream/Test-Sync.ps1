#Requires -Version 7.0
$ErrorActionPreference = 'Stop'
$sync = Join-Path $PSScriptRoot 'Sync-Moba.ps1'
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$suite = Join-Path $project ('.cache/moba-upstream-tests/' + [guid]::NewGuid().ToString('N'))
$utf8 = [Text.UTF8Encoding]::new($false)
$pin = '1111111111111111111111111111111111111111'
$next = '2222222222222222222222222222222222222222'
$paths = @('core/src/A.java', 'core/src/B.java')

function Save([string] $path, [string] $text) {
    $null = New-Item -ItemType Directory -Path ([IO.Path]::GetDirectoryName($path)) -Force
    [IO.File]::WriteAllText($path, $text, $utf8)
}
function Assert([bool] $condition, [string] $message) {
    if (-not $condition) { throw $message }
}
function Must-Fail([scriptblock] $operation, [string] $expected) {
    try { & $operation } catch {
        Assert ($_.Exception.Message.Contains($expected)) ('Unexpected failure: ' + $_.Exception.Message)
        return
    }
    throw ('Expected rejection: ' + $expected)
}
function Fixture([string] $name, [bool] $conflict = $false) {
    $root = Join-Path $suite $name
    $source = Join-Path $root 'source'
    $files = @()
    foreach ($path in $paths) {
        $baseline = 'tools/moba-upstream/baseline/' + [IO.Path]::GetFileName($path)
        Save (Join-Path $root $baseline) "first`nbase`nthird`nfourth`nfifth`nsixth`nlast`n"
        Save (Join-Path $root $path) "first`nlocal`nthird`nfourth`nfifth`nsixth`nlast`n"
        $remote = if ($conflict) { "first`nremote`nthird`nfourth`nfifth`nsixth`nlast`n" }
            else { "first`nbase`nthird`nfourth`nfifth`nsixth`nupstream`n" }
        Save (Join-Path $source $path) $remote
        $files += [ordered]@{ path = $path; baseline = $baseline; gitBlob = '';
            sha256 = (Get-FileHash -LiteralPath (Join-Path $root $baseline)).Hash.ToLowerInvariant() }
    }
    $manifest = [ordered]@{ schemaVersion = 1; repository = 'Veigar890/Warsmash-Mobile-MOBA';
        commit = $pin; engineReviewCommit = $pin; files = $files }
    Save (Join-Path $root 'tools/moba-upstream/manifest.json') ($manifest | ConvertTo-Json -Depth 12)
    Save (Join-Path $root 'tools/moba-upstream/local.patch') ''
    return [pscustomobject]@{ root = $root; source = $source;
        stage = Join-Path $root ('.cache/moba-upstream/' + $next) }
}

$clean = Fixture 'clean'
& $sync -Mode Prepare -Commit $next -ProjectRoot $clean.root -SourceDirectory $clean.source
Assert ([IO.File]::ReadAllText((Join-Path $clean.root $paths[0])).Contains('local')) 'Prepare changed live source.'
Assert (-not [IO.File]::ReadAllText((Join-Path $clean.root $paths[0])).Contains('upstream')) 'Prepare installed candidate.'
& $sync -Mode Apply -Commit $next -ProjectRoot $clean.root
$merged = [IO.File]::ReadAllText((Join-Path $clean.root $paths[0]))
Assert ($merged.Contains('local') -and $merged.Contains('upstream')) 'Three-way merge lost a change.'
$manifest = Get-Content -Raw (Join-Path $clean.root 'tools/moba-upstream/manifest.json') | ConvertFrom-Json
Assert ($manifest.commit -eq $next -and $manifest.engineReviewCommit -eq $pin) 'Pin or dependency review marker is wrong.'
Assert (Test-Path -LiteralPath (Join-Path $clean.stage ('backup/' + $paths[0]))) 'Apply did not back up source.'
& $sync -Mode Status -ProjectRoot $clean.root

$conflict = Fixture 'conflict' $true
& $sync -Mode Prepare -Commit $next -ProjectRoot $conflict.root -SourceDirectory $conflict.source
Must-Fail { & $sync -Mode Apply -Commit $next -ProjectRoot $conflict.root } 'Conflict markers remain'
Must-Fail { & $sync -Mode Resolve -Commit $next -ProjectRoot $conflict.root } 'Conflict markers remain'
foreach ($path in $paths) { Save (Join-Path $conflict.stage ('merged/' + $path)) "first`nreviewed resolution`nlast`n" }
& $sync -Mode Resolve -Commit $next -ProjectRoot $conflict.root
& $sync -Mode Apply -Commit $next -ProjectRoot $conflict.root
Assert ([IO.File]::ReadAllText((Join-Path $conflict.root $paths[1])).Contains('reviewed resolution')) 'Resolution was lost.'

$drift = Fixture 'drift'
& $sync -Mode Prepare -Commit $next -ProjectRoot $drift.root -SourceDirectory $drift.source
Save (Join-Path $drift.root $paths[1]) 'new local edit'
Must-Fail { & $sync -Mode Apply -Commit $next -ProjectRoot $drift.root } 'Local file changed after Prepare'
Assert (-not [IO.File]::ReadAllText((Join-Path $drift.root $paths[0])).Contains('upstream')) 'Rejected Apply partially wrote source.'

$tamper = Fixture 'tamper'
& $sync -Mode Prepare -Commit $next -ProjectRoot $tamper.root -SourceDirectory $tamper.source
Save (Join-Path $tamper.stage ('upstream/' + $paths[1])) 'modified upstream'
Must-Fail { & $sync -Mode Apply -Commit $next -ProjectRoot $tamper.root } 'Candidate was changed after Prepare'
Assert (-not [IO.File]::ReadAllText((Join-Path $tamper.root $paths[0])).Contains('upstream')) 'Tampered candidate partially wrote source.'
Write-Host 'PASS: clean merge, prepare isolation, backup, pin, conflict rejection/resolution, local drift and tamper rejection.'
Write-Host "Fixtures retained at $suite"
