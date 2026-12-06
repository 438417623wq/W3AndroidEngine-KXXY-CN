#Requires -Version 7.0
[CmdletBinding()]
param(
    [ValidateSet('Status', 'Diff', 'Prepare', 'Resolve', 'Apply', 'RefreshPatch')]
    [string] $Mode = 'Status',
    [string] $Commit,
    [string] $SourceDirectory,
    [string] $ProjectRoot = (Join-Path $PSScriptRoot '../..')
)

$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($ProjectRoot).TrimEnd([char]92, [char]47)
$utf8 = [Text.UTF8Encoding]::new($false)

function In-Project([string] $relative) {
    $resolved = [IO.Path]::GetFullPath((Join-Path $root $relative))
    if (-not $resolved.StartsWith($root + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Path is outside the project: $relative"
    }
    return $resolved
}

function Hash([string] $path) {
    return (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant()
}

function Git([string[]] $arguments) {
    $start = [Diagnostics.ProcessStartInfo]::new('git')
    $start.WorkingDirectory = $root
    $start.UseShellExecute = $false
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.StandardOutputEncoding = $utf8
    $start.StandardErrorEncoding = $utf8
    foreach ($argument in $arguments) { $start.ArgumentList.Add($argument) }
    $process = [Diagnostics.Process]::Start($start)
    try {
        $output = $process.StandardOutput.ReadToEndAsync()
        $errors = $process.StandardError.ReadToEndAsync()
        $process.WaitForExit()
        return [pscustomobject]@{
            code = $process.ExitCode
            output = $output.GetAwaiter().GetResult()
            errors = $errors.GetAwaiter().GetResult()
        }
    } finally { $process.Dispose() }
}

function Save-Json([string] $path, $value) {
    [IO.File]::WriteAllText($path, ($value | ConvertTo-Json -Depth 12) + [char]10, $utf8)
}

$manifestPath = In-Project 'tools/moba-upstream/manifest.json'
$manifest = Get-Content -LiteralPath $manifestPath -Raw | ConvertFrom-Json
if ($manifest.schemaVersion -ne 1 -or $manifest.repository -ne 'Veigar890/Warsmash-Mobile-MOBA') {
    throw 'Unsupported MOBA manifest.'
}
foreach ($file in $manifest.files) {
    $baseline = In-Project $file.baseline
    $null = In-Project $file.path
    if ((Hash $baseline) -ne $file.sha256) { throw "Pinned baseline was changed: $($file.baseline)" }
}

function Write-LocalPatch {
    $patch = [Text.StringBuilder]::new()
    foreach ($file in $manifest.files) {
        $diff = Git @('diff', '--no-index', '--ignore-space-at-eol', '--', (In-Project $file.baseline), (In-Project $file.path))
        if ($diff.code -gt 1) { throw $diff.errors }
        if ($diff.code -eq 1) {
            $lines = $diff.output.Replace(([string][char]13), '').Split([char]10)
            $null = $patch.AppendLine("diff --git a/$($file.path) b/$($file.path)")
            foreach ($line in $lines | Select-Object -Skip 1) {
                if ($line.StartsWith('index ')) { continue }
                if ($line.StartsWith('--- ')) { $line = "--- a/$($file.path)" }
                if ($line.StartsWith('+++ ')) { $line = "+++ b/$($file.path)" }
                $null = $patch.AppendLine($line)
            }
        }
    }
    [IO.File]::WriteAllText((In-Project 'tools/moba-upstream/local.patch'),
        $patch.ToString().Replace(([string][char]13), ''), $utf8)
}

if ($Mode -in @('Status', 'Diff', 'RefreshPatch')) {
    Write-Host "MOBA upstream: $($manifest.repository) @ $($manifest.commit)"
    foreach ($file in $manifest.files) {
        $diff = Git @('diff', '--no-index', '--ignore-space-at-eol', '--', (In-Project $file.baseline), (In-Project $file.path))
        if ($diff.code -gt 1) { throw $diff.errors }
        $state = if ($diff.code -eq 0) { 'upstream' } else { 'local adaptation' }
        Write-Host "[$state] $($file.path)"
        if ($Mode -eq 'Diff' -and $diff.code -eq 1) { Write-Output $diff.output }
    }
    if ($manifest.engineReviewCommit -ne $manifest.commit) {
        Write-Warning "Engine dependencies were reviewed at $($manifest.engineReviewCommit); review upstream changes before shipping."
    }
    if ($Mode -eq 'RefreshPatch') { Write-LocalPatch }
    return
}

if ($Commit -notmatch '^[0-9a-fA-F]{40}$') { throw 'Supply a complete 40-character upstream commit with -Commit.' }
$Commit = $Commit.ToLowerInvariant()
$stage = In-Project ('.cache/moba-upstream/' + $Commit)
$candidatePath = Join-Path $stage 'candidate.json'

if ($Mode -eq 'Prepare') {
    if (Test-Path -LiteralPath $stage) { throw "Candidate already exists: $stage. Inspect or move it before preparing again." }
    $null = New-Item -ItemType Directory -Path $stage -Force
    $prepared = [Collections.Generic.List[object]]::new()
    foreach ($file in $manifest.files) {
        $live = In-Project $file.path
        $baseline = In-Project $file.baseline
        $remote = Join-Path $stage ('upstream/' + $file.path)
        $local = Join-Path $stage ('local/' + $file.path)
        $merged = Join-Path $stage ('merged/' + $file.path)
        foreach ($path in @($remote, $local, $merged)) {
            $null = New-Item -ItemType Directory -Path ([IO.Path]::GetDirectoryName($path)) -Force
        }
        [IO.File]::Copy($live, $local)
        if ($SourceDirectory) {
            # Offline fixtures or a previously downloaded, verified source snapshot.
            [IO.File]::Copy((Join-Path $SourceDirectory $file.path), $remote)
        } else {
            $uri = "https://raw.githubusercontent.com/$($manifest.repository)/$Commit/$($file.path)"
            Invoke-WebRequest -Uri $uri -OutFile $remote -TimeoutSec 60
        }
        $blob = Git @('hash-object', '--no-filters', '--', $remote)
        if ($blob.code -ne 0) { throw $blob.errors }
        if ($Commit -eq $manifest.commit -and $blob.output.Trim() -ne $file.gitBlob) {
            throw "Source snapshot does not match the pinned commit: $($file.path)"
        }
        # Normalize only the temporary merge inputs; live files are untouched during Prepare.
        $baseInput = Join-Path $stage ('base/' + $file.path)
        $null = New-Item -ItemType Directory -Path ([IO.Path]::GetDirectoryName($baseInput)) -Force
        foreach ($pair in @(@($baseline, $baseInput), @($local, $local))) {
            [IO.File]::WriteAllText($pair[1], [IO.File]::ReadAllText($pair[0]).Replace("`r`n", "`n"), $utf8)
        }
        $remoteInput = Join-Path $stage ('remote-merge/' + $file.path)
        $null = New-Item -ItemType Directory -Path ([IO.Path]::GetDirectoryName($remoteInput)) -Force
        [IO.File]::WriteAllText($remoteInput, [IO.File]::ReadAllText($remote).Replace("`r`n", "`n"), $utf8)
        $merge = Git @('merge-file', '--diff3', '-p', '-L', 'LOCAL', '-L', 'PINNED_UPSTREAM', '-L', 'NEW_UPSTREAM',
            $local, $baseInput, $remoteInput)
        if ($merge.code -ge 128 -or $merge.code -lt 0) { throw $merge.errors }
        [IO.File]::WriteAllText($merged, $merge.output, $utf8)
        $prepared.Add([ordered]@{
            path = $file.path; localSha256 = Hash $live; upstreamSha256 = Hash $remote
            upstreamGitBlob = $blob.output.Trim(); mergedSha256 = Hash $merged; conflicts = $merge.code
        })
        Write-Host "[$($merge.code) conflicts] $($file.path)"
    }
    Save-Json $candidatePath ([ordered]@{
        schemaVersion = 1; baseCommit = $manifest.commit; commit = $Commit
        manifestSha256 = Hash $manifestPath; files = @($prepared.ToArray())
    })
    Write-Host "Candidate saved to $stage. Review merged files and engine dependencies before Apply."
    return
}

$candidate = Get-Content -LiteralPath $candidatePath -Raw | ConvertFrom-Json
if ($candidate.schemaVersion -ne 1 -or $candidate.commit -ne $Commit -or
    $candidate.baseCommit -ne $manifest.commit -or $candidate.manifestSha256 -ne (Hash $manifestPath)) {
    throw 'Candidate was prepared against a different baseline or manifest.'
}
if ($candidate.files.Count -ne $manifest.files.Count) { throw 'Candidate file list is incomplete.' }
foreach ($file in $manifest.files) {
    $record = @($candidate.files | Where-Object path -eq $file.path)
    if ($record.Count -ne 1) { throw "Missing or duplicated candidate: $($file.path)" }
    $record = $record[0]
    $remote = Join-Path $stage ('upstream/' + $file.path)
    $merged = Join-Path $stage ('merged/' + $file.path)
    if ((Hash (In-Project $file.path)) -ne $record.localSha256) { throw "Local file changed after Prepare: $($file.path)" }
    if ((Hash $remote) -ne $record.upstreamSha256) {
        throw "Candidate was changed after Prepare: $($file.path)"
    }
    if ([IO.File]::ReadAllText($merged) -match '(?m)^(<<<<<<<|\|\|\|\|\|\|\||=======|>>>>>>>)') {
        throw "Conflict markers remain: $($file.path). Edit the merged file, then run -Mode Resolve."
    }
    if ($Mode -ne 'Resolve') {
        if ($record.conflicts -ne 0) { throw "Unresolved merge: $($file.path). Edit the merged file, then run -Mode Resolve." }
        if ((Hash $merged) -ne $record.mergedSha256) { throw "Merged file changed; review it and run -Mode Resolve: $($file.path)" }
    }
}
if ($Mode -eq 'Resolve') {
    foreach ($record in $candidate.files) {
        $record.conflicts = 0
        $record.mergedSha256 = Hash (Join-Path $stage ('merged/' + $record.path))
    }
    Save-Json $candidatePath $candidate
    Write-Host 'Recorded reviewed merge resolutions. Run Apply to install the candidate.'
    return
}

# Back up all destinations before replacing any of them, including the pin and generated local patch.
$destinations = @($manifest.files | ForEach-Object { $_.path; $_.baseline }) +
    @('tools/moba-upstream/manifest.json', 'tools/moba-upstream/local.patch')
foreach ($relative in $destinations) {
    $backup = Join-Path $stage ('backup/' + $relative)
    if (Test-Path -LiteralPath $backup) { throw 'This candidate has already been applied or has an existing backup.' }
    $null = New-Item -ItemType Directory -Path ([IO.Path]::GetDirectoryName($backup)) -Force
    if (Test-Path -LiteralPath (In-Project $relative)) { [IO.File]::Copy((In-Project $relative), $backup) }
}
try {
    foreach ($file in $manifest.files) {
        $record = $candidate.files | Where-Object path -eq $file.path
        [IO.File]::Copy((Join-Path $stage ('merged/' + $file.path)), (In-Project $file.path), $true)
        [IO.File]::Copy((Join-Path $stage ('upstream/' + $file.path)), (In-Project $file.baseline), $true)
        $file.sha256 = $record.upstreamSha256
        $file.gitBlob = $record.upstreamGitBlob
    }
    $manifest.commit = $Commit
    Save-Json $manifestPath $manifest
    Write-LocalPatch
} catch {
    foreach ($relative in $destinations) {
        $backup = Join-Path $stage ('backup/' + $relative)
        if (Test-Path -LiteralPath $backup) { [IO.File]::Copy($backup, (In-Project $relative), $true) }
    }
    throw
}
Write-Host "Applied MOBA controls at $Commit. Run core tests and Android build; review engineChanges before shipping."
