# LOAD-007 performance baseline.
# One Java process, then two. Warmup 15s, measurement 45s. Five users are not started.
# Does not change product code, container limits, or LOAD-005 / LOAD-006 scenarios.

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

. (Join-Path $PSScriptRoot "_LoadCommon.ps1")

$root = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$jar = Join-Path $root "tmp-load-runner\target\tmp-load-runner-0.1.0-SNAPSHOT.jar"
if (-not (Test-Path -LiteralPath $jar)) {
    throw "Runner jar not found. Build tmp-load-runner first."
}

$paths = Get-TmpLoadPaths
$dash = [char]0x2014
$reportRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-007"
$secretRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\secrets\LOAD-007"
New-Item -ItemType Directory -Force -Path $reportRoot | Out-Null
$invariant = [System.Globalization.CultureInfo]::InvariantCulture

$forbiddenEnv = @(
    "SPRING_DATASOURCE_URL", "SPRING_DATASOURCE_USERNAME", "SPRING_DATASOURCE_PASSWORD",
    "SPRING_PROFILES_ACTIVE", "SPRING_PROFILES_INCLUDE", "SPRING_CONFIG_LOCATION",
    "SPRING_CONFIG_ADDITIONAL_LOCATION", "TMP_DB_URL", "TMP_DB_USERNAME", "TMP_DB_PASSWORD",
    "TMP_PROFILE", "TMP_LOAD_IDLE_ACK"
)

function Hide-SecretText([string] $text) {
    if ([string]::IsNullOrEmpty($text)) { return "" }
    return [regex]::Replace($text, "(?i)(password|activation|secret)\s*[=:]\s*\S+", '$1=[redacted]')
}

function Format-MiB([int64] $bytes) {
    if ($bytes -lt 0) { return "UNKNOWN" }
    return ("{0:N1} MiB" -f ($bytes / 1MB))
}

function Convert-SizeToBytes([string] $token) {
    $trimmed = $token.Trim()
    if ($trimmed -notmatch "^([0-9]+(?:[.,][0-9]+)?)([KMGT]i?B|B)$") {
        throw "Unparsed size token."
    }
    $number = [double]::Parse(($matches[1].Replace(",", ".")), $invariant)
    $factor = switch ($matches[2]) {
        "B" { 1 } "KiB" { 1024 } "MiB" { 1048576 } "GiB" { 1073741824 }
        "KB" { 1000 } "MB" { 1000000 } "GB" { 1000000000 }
        default { throw "Unknown size unit." }
    }
    return [int64][math]::Round($number * $factor)
}

if (-not ("LoadMemoryStatus" -as [type])) {
    Add-Type @"
using System;
using System.Runtime.InteropServices;
public class LoadMemoryStatus {
    [StructLayout(LayoutKind.Sequential)]
    public struct Status {
        public uint dwLength;
        public uint dwMemoryLoad;
        public ulong ullTotalPhys;
        public ulong ullAvailPhys;
        public ulong ullTotalPageFile;
        public ulong ullAvailPageFile;
        public ulong ullTotalVirtual;
        public ulong ullAvailVirtual;
        public ulong ullAvailExtendedVirtual;
    }
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool GlobalMemoryStatusEx(ref Status lpBuffer);
}
"@
}

function Get-MemoryStatus {
    $status = New-Object LoadMemoryStatus+Status
    $status.dwLength = [System.Runtime.InteropServices.Marshal]::SizeOf($status)
    $ok = [LoadMemoryStatus]::GlobalMemoryStatusEx([ref]$status)
    if (-not $ok) { throw "GlobalMemoryStatusEx failed" }
    $pageUsed = [int64]0
    foreach ($page in @(Get-CimInstance Win32_PageFileUsage -ErrorAction SilentlyContinue)) {
        $pageUsed += [int64]$page.CurrentUsage * 1MB
    }
    return [pscustomobject]@{ Available = [int64]$status.ullAvailPhys; PageUsed = $pageUsed }
}

function Get-LoadRunnerPids {
    $found = @()
    foreach ($proc in @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe'")) {
        $command = [string]$proc.CommandLine
        if ($command -like "*tmp-load-runner*") { $found += [int]$proc.ProcessId }
    }
    return $found
}

function Invoke-PgScalar([string] $sql) {
    $raw = docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c $sql
    if ($LASTEXITCODE -ne 0) { throw "Read-only psql failed." }
    return ([string]$raw).Trim()
}

function Start-StreamPump($process, $queue, [bool] $useError) {
    $runspace = [runspacefactory]::CreateRunspace()
    $runspace.Open()
    $powershell = [powershell]::Create()
    $powershell.Runspace = $runspace
    $script = @'
param($targetProcess, $targetQueue, $readError)
$stream = $targetProcess.StandardOutput
if ($readError) { $stream = $targetProcess.StandardError }
while ($null -ne ($line = $stream.ReadLine())) { $targetQueue.Enqueue($line) }
'@
    [void]$powershell.AddScript($script).AddArgument($process).AddArgument($queue).AddArgument($useError)
    return @{ Powershell = $powershell; Runspace = $runspace; Handle = $powershell.BeginInvoke() }
}

function Stop-StreamPump($pump) {
    if (-not $pump) { return }
    try { $pump.Powershell.EndInvoke($pump.Handle) | Out-Null }
    finally { $pump.Powershell.Dispose(); $pump.Runspace.Close(); $pump.Runspace.Dispose() }
}

function Start-LoadJava([string[]] $arguments) {
    $quoted = @()
    foreach ($arg in $arguments) {
        if ($arg -match '[\s"]') { $quoted += ('"{0}"' -f $arg) }
        else { $quoted += $arg }
    }
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = "java"
    $psi.Arguments = ($quoted -join " ")
    $psi.WorkingDirectory = $root
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    foreach ($name in $forbiddenEnv) {
        if ($psi.EnvironmentVariables.ContainsKey($name)) {
            [void]$psi.EnvironmentVariables.Remove($name)
        }
    }
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $psi
    [void]$process.Start()
    $stdout = New-Object System.Collections.Concurrent.ConcurrentQueue[string]
    $stderr = New-Object System.Collections.Concurrent.ConcurrentQueue[string]
    return @{
        Process = $process
        Stdout = $stdout
        Stderr = $stderr
        OutLines = (New-Object System.Collections.Generic.List[string])
        ErrLines = (New-Object System.Collections.Generic.List[string])
        OutPump = (Start-StreamPump $process $stdout $false)
        ErrPump = (Start-StreamPump $process $stderr $true)
    }
}

function Receive-Handle($handle) {
    if (-not $handle) { return }
    Receive-Queue $handle.Stdout $handle.OutLines
    Receive-Queue $handle.Stderr $handle.ErrLines
}

function Receive-Queue($queue, $list) {
    $line = $null
    while ($queue.TryDequeue([ref]$line)) {
        $safe = Hide-SecretText ([string]$line)
        [void]$list.Add($safe)
        if ($safe -match "^(SEED_|PRODUCTION_|READY |STARTUP_|AUTH_|PREFLIGHT_|SYNC_|STOP_|SESSION_|INSPECT_|FREE_DISK|OP_ERROR|LOAD_RUNNER_)") {
            Write-Host $safe
        }
    }
}

function Get-CapturedText($handle, [string] $which) {
    Receive-Handle $handle
    $list = $handle.OutLines
    if ($which -eq "err") { $list = $handle.ErrLines }
    return ($list -join "`n")
}

function Stop-LoadJava($handle) {
    if (-not $handle) { return }
    try {
        if (-not $handle.Process.HasExited) {
            $handle.Process.Kill()
            $handle.Process.WaitForExit(15000) | Out-Null
        }
    } catch { }
    Stop-StreamPump $handle.OutPump
    Stop-StreamPump $handle.ErrPump
    $handle.OutPump = $null
    $handle.ErrPump = $null
}

function Wait-Java($handle, [int] $timeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        Receive-Handle $handle
        if ($handle.Process.HasExited) {
            Stop-StreamPump $handle.OutPump
            Stop-StreamPump $handle.ErrPump
            $handle.OutPump = $null
            $handle.ErrPump = $null
            Receive-Handle $handle
            return $true
        }
        Start-Sleep -Milliseconds 400
    }
    Stop-LoadJava $handle
    Receive-Handle $handle
    return $false
}

function Get-ProcessSample([int] $processId) {
    $proc = Get-Process -Id $processId -ErrorAction SilentlyContinue
    if (-not $proc) { return $null }
    $cpu = [int64]0
    if ($null -ne $proc.TotalProcessorTime) { $cpu = [int64]$proc.TotalProcessorTime.TotalMilliseconds }
    return [pscustomobject]@{
        WorkingSet = [int64]$proc.WorkingSet64
        PrivateBytes = [int64]$proc.PrivateMemorySize64
        CpuMs = $cpu
        Threads = [int]@($proc.Threads).Count
    }
}

function Read-SummaryValue([string] $text, [string] $key) {
    foreach ($line in ($text -split "`r?`n")) {
        if ($line.StartsWith($key + "=")) { return $line.Substring($key.Length + 1).Trim() }
    }
    return ""
}

function Get-PhasePeaks([string] $text) {
    $heap = [int64]0; $active = 0; $waiting = 0; $threads = 0
    $gcCount = [int64]-1; $gcTime = [int64]-1; $firstGc = [int64]-1; $firstGcTime = [int64]-1
    foreach ($line in ($text -split "`r?`n")) {
        if (-not $line.StartsWith("PHASE_MARK ")) { continue }
        $map = @{}
        foreach ($part in ($line -split " ")) {
            if ($part -match "^([A-Za-z0-9_]+)=(.*)$") { $map[$matches[1]] = $matches[2] }
        }
        if ($map.ContainsKey("heap_used") -and [int64]$map["heap_used"] -gt $heap) { $heap = [int64]$map["heap_used"] }
        if ($map.ContainsKey("hikari_active") -and [int]$map["hikari_active"] -gt $active) { $active = [int]$map["hikari_active"] }
        if ($map.ContainsKey("hikari_awaiting") -and [int]$map["hikari_awaiting"] -gt $waiting) { $waiting = [int]$map["hikari_awaiting"] }
        if ($map.ContainsKey("jvm_threads") -and [int]$map["jvm_threads"] -gt $threads) { $threads = [int]$map["jvm_threads"] }
        if ($map.ContainsKey("gc_count")) {
            $gcCount = [int64]$map["gc_count"]
            if ($firstGc -lt 0) { $firstGc = $gcCount }
        }
        if ($map.ContainsKey("gc_time_ms")) {
            $gcTime = [int64]$map["gc_time_ms"]
            if ($firstGcTime -lt 0) { $firstGcTime = $gcTime }
        }
    }
    $gcDelta = 0L; $gcTimeDelta = 0L
    if ($firstGc -ge 0 -and $gcCount -ge $firstGc) { $gcDelta = $gcCount - $firstGc }
    if ($firstGcTime -ge 0 -and $gcTime -ge $firstGcTime) { $gcTimeDelta = $gcTime - $firstGcTime }
    return [pscustomobject]@{
        Heap = $heap; HikariActive = $active; HikariWaiting = $waiting; JvmThreads = $threads
        GcCount = $gcDelta; GcTimeMs = $gcTimeDelta
    }
}

function Test-LoadPreconditions {
    $problems = New-Object System.Collections.Generic.List[string]
    $running = @(Get-LoadRunnerPids)
    if ($running.Count -gt 0) { $problems.Add("another tmp-load-runner process is active") }
    $memory = Get-MemoryStatus
    if ($memory.Available -lt (2560L * 1MB)) { $problems.Add("available physical memory is below 2560 MiB") }
    $disk = [int64](Get-PSDrive -Name C).Free
    if ($disk -lt 1000000000L) { $problems.Add("free disk on C: is below 1 GiB") }
    $inspect = docker inspect tmp-load-pg --format "{{.State.Status}}|{{.HostConfig.Memory}}|{{.HostConfig.NanoCpus}}"
    if ($LASTEXITCODE -ne 0) {
        $problems.Add("tmp-load-pg is not available")
    } else {
        $parts = ([string]$inspect).Trim().Split("|")
        if ($parts.Count -ne 3 -or $parts[0] -ne "running") { $problems.Add("tmp-load-pg is not running") }
        if ($parts.Count -eq 3 -and $parts[1] -ne "1073741824") { $problems.Add("container memory limit is not 1 GiB") }
        if ($parts.Count -eq 3 -and $parts[2] -ne "2000000000") { $problems.Add("container CPU limit is not 2") }
    }
    try {
        $version = Invoke-PgScalar "SHOW server_version;"
        if (-not $version.StartsWith("16.")) { $problems.Add("PostgreSQL version is not 16") }
        $flyway = Invoke-PgScalar "SELECT count(*) FILTER (WHERE success), count(*) FILTER (WHERE NOT success) FROM flyway_schema_history;"
        if ($flyway -ne "59|0") { $problems.Add("Flyway is not successful V1-V59") }
    } catch {
        $problems.Add("PostgreSQL read-only check failed")
    }
    if (-not (Test-Path -LiteralPath $paths.CredFile)) {
        $problems.Add("load credential file is missing")
    } else {
        $map = Read-TmpLoadEnvFile -Path $paths.CredFile
        $url = [string]$map["TMP_LOAD_DB_URL"]
        $user = [string]$map["TMP_LOAD_DB_USERNAME"]
        $urlOk = ($url -eq "jdbc:postgresql://127.0.0.1:55433/tmp_load_test" -and $user -eq "tmp_load_app")
        foreach ($fragment in $paths.ForbiddenUrlFragments) {
            if ($url -like "*${fragment}*") { $urlOk = $false }
        }
        if (-not $urlOk) { $problems.Add("JDBC target is not the load-test allowlist") }
    }
    return [pscustomobject]@{ Problems = $problems; Memory = $memory; Disk = $disk }
}

function Invoke-BaselineRun([string] $profile, [int] $userCount, [int64] $pageBaseline) {
    $runDir = Join-Path $reportRoot ("runs\" + $profile + "-" + $userCount)
    $sync = Join-Path $runDir "sync"
    New-Item -ItemType Directory -Force -Path $sync | Out-Null
    Get-ChildItem -LiteralPath $sync -Force -ErrorAction SilentlyContinue | Remove-Item -Force
    $planA = Join-Path $secretRoot "actor-a.plan"
    $planB = Join-Path $secretRoot "actor-b.plan"
    $actorA = Start-LoadJava @(
        "-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar,
        "baseline-session", $planA, $profile, $sync, "15000", "45000")
    $readyA = Wait-Ready (Join-Path $sync "ready-A") $actorA 180
    $actorB = $null
    $readyB = $true
    if ($userCount -eq 2) { $readyB = $false }
    if ($readyA -and $userCount -eq 2) {
        $actorB = Start-LoadJava @(
            "-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar,
            "baseline-session", $planB, $profile, $sync, "15000", "45000")
        $readyB = Wait-Ready (Join-Path $sync "ready-B") $actorB 180
    }
    $safeguard = $false
    $peaks = New-ResourcePeaks
    if ($readyA -and $readyB) {
        $startAt = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() + 500
        Set-Content -LiteralPath (Join-Path $sync "start") -Encoding ascii -Value "$startAt"
        $deadline = (Get-Date).AddSeconds(130)
        $lowMemoryStreak = 0
        while ((Get-Date) -lt $deadline) {
            Receive-Handle $actorA
            if ($actorB) { Receive-Handle $actorB }
            Update-Peaks $peaks $actorA $actorB $pageBaseline
            if ($peaks.Safeguard) { $lowMemoryStreak++ } else { $lowMemoryStreak = 0 }
            if ($lowMemoryStreak -ge 2 -or $peaks.DiskStop) {
                $safeguard = $true
                Set-Content -LiteralPath (Join-Path $sync "abort") -Encoding ascii -Value "safeguard"
                break
            }
            $doneA = $actorA.Process.HasExited
            $doneB = (-not $actorB) -or $actorB.Process.HasExited
            if ($doneA -and $doneB) { break }
            Start-Sleep -Seconds 3
        }
    } else {
        Set-Content -LiteralPath (Join-Path $sync "abort") -Encoding ascii -Value "not-ready"
    }
    $finishedA = Wait-Java $actorA 30
    $finishedB = $true
    if ($actorB) { $finishedB = Wait-Java $actorB 30 }
    $outA = Get-CapturedText $actorA "out"
    $errA = Get-CapturedText $actorA "err"
    $outB = ""
    $errB = ""
    if ($actorB) {
        $outB = Get-CapturedText $actorB "out"
        $errB = Get-CapturedText $actorB "err"
    }
    $utf8 = New-Object System.Text.UTF8Encoding $false
    [System.IO.File]::WriteAllText((Join-Path $runDir "actor-a.stdout.txt"), $outA, $utf8)
    [System.IO.File]::WriteAllText((Join-Path $runDir "actor-a.stderr.txt"), $errA, $utf8)
    [System.IO.File]::WriteAllText((Join-Path $runDir "actor-b.stdout.txt"), $outB, $utf8)
    [System.IO.File]::WriteAllText((Join-Path $runDir "actor-b.stderr.txt"), $errB, $utf8)
    $samples = @()
    $sampleA = Join-Path $runDir "samples-A.txt"
    if (Test-Path -LiteralPath $sampleA) { $samples += $sampleA }
    $sampleB = Join-Path $runDir "samples-B.txt"
    if ($userCount -eq 2 -and (Test-Path -LiteralPath $sampleB)) { $samples += $sampleB }
    $summary = ""
    if ($samples.Count -gt 0) {
        $summarizer = Start-LoadJava (@("-Xmx256m", "-jar", $jar, "summarize-baseline") + $samples)
        [void](Wait-Java $summarizer 60)
        $summary = Get-CapturedText $summarizer "out"
        [System.IO.File]::WriteAllText((Join-Path $runDir "summary.txt"), $summary, $utf8)
    }
    $phase = Get-PhasePeaks ($outA + "`n" + $outB)
    $exitA = -1
    $exitB = -1
    if ($finishedA) { $exitA = [int]$actorA.Process.ExitCode }
    if ($actorB -and $finishedB) { $exitB = [int]$actorB.Process.ExitCode }
    return [pscustomobject]@{
        Profile = $profile; Users = $userCount; Summary = $summary; Safeguard = $safeguard
        ExitA = $exitA; ExitB = $exitB; Ready = ($readyA -and $readyB)
        Peaks = $peaks; Phase = $phase
        StartupA = (Read-SummaryValue $outA "STARTUP_MS")
        StartupB = (Read-SummaryValue $outB "STARTUP_MS")
    }
}

function Wait-Ready([string] $path, $handle, [int] $seconds) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        Receive-Handle $handle
        if (Test-Path -LiteralPath $path) { return $true }
        if ($handle.Process.HasExited) { return $false }
        Start-Sleep -Milliseconds 400
    }
    return $false
}

function New-ResourcePeaks {
    return [pscustomobject]@{
        WorkingSet = [int64]0; PrivateBytes = [int64]0; CpuMs = [int64]0; Threads = 0
        PgActive = 0; PgLong = 0; PgLocks = 0; PgConnections = 0
        DeadlockStart = [int64]-1; DeadlockEnd = [int64]-1
        XactStart = [int64]-1; XactEnd = [int64]-1
        PgRam = [int64]0; PgCpu = 0.0; HostFreeMin = [int64]::MaxValue
        Safeguard = $false; DiskStop = $false
    }
}

function Update-Peaks($peaks, $actorA, $actorB, [int64] $pageBaseline) {
    foreach ($handle in @($actorA, $actorB)) {
        if (-not $handle) { continue }
        $sample = Get-ProcessSample $handle.Process.Id
        if (-not $sample) { continue }
        if ($sample.WorkingSet -gt $peaks.WorkingSet) { $peaks.WorkingSet = $sample.WorkingSet }
        if ($sample.PrivateBytes -gt $peaks.PrivateBytes) { $peaks.PrivateBytes = $sample.PrivateBytes }
        if ($sample.CpuMs -gt $peaks.CpuMs) { $peaks.CpuMs = $sample.CpuMs }
        if ($sample.Threads -gt $peaks.Threads) { $peaks.Threads = $sample.Threads }
    }
    try {
        $row = Invoke-PgScalar "SELECT (SELECT count(*) FROM pg_stat_activity WHERE datname = 'tmp_load_test' AND state = 'active'), (SELECT count(*) FROM pg_stat_activity WHERE datname = 'tmp_load_test' AND state = 'active' AND now() - query_start > interval '2 seconds'), (SELECT count(*) FROM pg_stat_activity WHERE datname = 'tmp_load_test' AND wait_event_type = 'Lock'), (SELECT count(*) FROM pg_stat_activity WHERE datname = 'tmp_load_test'), (SELECT deadlocks FROM pg_stat_database WHERE datname = 'tmp_load_test'), (SELECT xact_commit FROM pg_stat_database WHERE datname = 'tmp_load_test')"
        $fields = $row.Split("|")
        if ([int]$fields[0] -gt $peaks.PgActive) { $peaks.PgActive = [int]$fields[0] }
        if ([int]$fields[1] -gt $peaks.PgLong) { $peaks.PgLong = [int]$fields[1] }
        if ([int]$fields[2] -gt $peaks.PgLocks) { $peaks.PgLocks = [int]$fields[2] }
        if ([int]$fields[3] -gt $peaks.PgConnections) { $peaks.PgConnections = [int]$fields[3] }
        if ($peaks.DeadlockStart -lt 0) { $peaks.DeadlockStart = [int64]$fields[4] }
        $peaks.DeadlockEnd = [int64]$fields[4]
        if ($peaks.XactStart -lt 0) { $peaks.XactStart = [int64]$fields[5] }
        $peaks.XactEnd = [int64]$fields[5]
    } catch { }
    try {
        $stats = docker stats --no-stream --format "{{.CPUPerc}}|{{.MemUsage}}" tmp-load-pg
        if ($LASTEXITCODE -eq 0) {
            $parts = ([string]$stats).Trim().Split("|")
            $cpu = [double]::Parse($parts[0].Trim().TrimEnd("%").Replace(",", "."), $invariant)
            if ($cpu -gt $peaks.PgCpu) { $peaks.PgCpu = $cpu }
            $used = Convert-SizeToBytes (($parts[1] -split "/")[0].Trim())
            if ($used -gt $peaks.PgRam) { $peaks.PgRam = $used }
        }
    } catch { }
    $memory = Get-MemoryStatus
    if ($memory.Available -lt $peaks.HostFreeMin) { $peaks.HostFreeMin = $memory.Available }
    $pageGrowth = $memory.PageUsed - $pageBaseline
    $peaks.Safeguard = ($memory.Available -lt (1024L * 1MB) -and $pageGrowth -gt (256L * 1MB))
    $disk = [int64](Get-PSDrive -Name C).Free
    $peaks.DiskStop = ($disk -lt 1000000000L)
}

function Get-Numeric([string] $text) {
    if ([string]::IsNullOrWhiteSpace($text) -or $text -eq "n/a") { return $null }
    return [double]::Parse($text, $invariant)
}

function Format-Ratio($numerator, $denominator) {
    $left = Get-Numeric $numerator
    $right = Get-Numeric $denominator
    if ($null -eq $left -or $null -eq $right -or $right -eq 0) { return "n/a" }
    return ($left / $right).ToString("0.00", $invariant)
}

$pre = Test-LoadPreconditions
if ($pre.Problems.Count -gt 0) {
    $blocked = "LOAD-007 $dash BLOCKED`r`n" + ($pre.Problems -join "`r`n")
    $utf8 = New-Object System.Text.UTF8Encoding $false
    [System.IO.File]::WriteAllText((Join-Path $reportRoot "BASELINE-REPORT.txt"), $blocked, $utf8)
    Write-Host $blocked
    exit 2
}

Write-Host "LOAD-007 prepare 100 orders"
$prepare = Start-LoadJava @("-Xmx768m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "prepare-baseline", "100")
$prepareOk = Wait-Java $prepare 2700
$prepareOut = Get-CapturedText $prepare "out"
$prepareErr = Get-CapturedText $prepare "err"
$utf8 = New-Object System.Text.UTF8Encoding $false
[System.IO.File]::WriteAllText((Join-Path $reportRoot "prepare.stdout.txt"), $prepareOut, $utf8)
[System.IO.File]::WriteAllText((Join-Path $reportRoot "prepare.stderr.txt"), $prepareErr, $utf8)
if (-not $prepareOk -or $prepare.Process.ExitCode -ne 0) {
    $blocked = "LOAD-007 $dash BLOCKED`r`nDataset preparation failed."
    [System.IO.File]::WriteAllText((Join-Path $reportRoot "BASELINE-REPORT.txt"), $blocked, $utf8)
    Write-Host $blocked
    exit 2
}

$pageBaseline = (Get-MemoryStatus).PageUsed
$runs = @()
$stopAll = $false
foreach ($profile in @("READ", "MIXED")) {
    foreach ($userCount in @(1, 2)) {
        if ($stopAll) { break }
        Write-Host ("LOAD-007 profile {0} users {1}" -f $profile, $userCount)
        $run = Invoke-BaselineRun -profile $profile -userCount $userCount -pageBaseline $pageBaseline
        $runs += $run
        if ($run.Safeguard) { $stopAll = $true }
    }
}

Write-Host "LOAD-007 inspect"
$catalog = Join-Path $reportRoot "catalog.txt"
$inspectProc = Start-LoadJava @("-Xmx256m", "-jar", $jar, "inspect-baseline", $catalog)
$inspectFinished = Wait-Java $inspectProc 180
$inspectOut = Get-CapturedText $inspectProc "out"
$inspectErr = Get-CapturedText $inspectProc "err"
[System.IO.File]::WriteAllText((Join-Path $reportRoot "inspect.stdout.txt"), $inspectOut, $utf8)
[System.IO.File]::WriteAllText((Join-Path $reportRoot "inspect.stderr.txt"), $inspectErr, $utf8)
$inspectOk = $inspectFinished -and $inspectProc.Process.ExitCode -eq 0 -and ($inspectOut -match "INSPECT_OK=true")

$report = New-Object System.Text.StringBuilder
[void]$report.AppendLine("LOAD-007 performance baseline")
[void]$report.AppendLine("dataset=100 orders, 1 position, 3 specification lines, customer LOAD-007")
[void]$report.AppendLine("largerCountsNotRun=500,1000")
[void]$report.AppendLine("warmupSeconds=15")
[void]$report.AppendLine("measureSeconds=45")
[void]$report.AppendLine("hikariMaximumPoolSize=2")
[void]$report.AppendLine("sessionHeap=-Xmx512m")
[void]$report.AppendLine("seedHeap=-Xmx768m")
[void]$report.AppendLine("profiles=READ then MIXED; one user then two users")
[void]$report.AppendLine("readCycle=worklist,search_orders,get_order,get_order_items,get_specification,stock_summaries,stock_cells,production_list,production_view")
[void]$report.AppendLine("mixedCycle=8 reads and 2 independent writes (create_order, receipt) per 10 calls")
[void]$report.AppendLine("isolationContainer=tmp-load-pg")
[void]$report.AppendLine("isolationDatabase=tmp_load_test")
[void]$report.AppendLine("isolationUser=tmp_load_app")
[void]$report.AppendLine("isolationJdbc=jdbc:postgresql://127.0.0.1:55433/tmp_load_test")
[void]$report.AppendLine("forbiddenTargetsNotUsed=tmp_pilot,tmp_multi_client_test")
[void]$report.AppendLine("")
[void]$report.AppendLine("SEED")
[void]$report.AppendLine($prepareOut.Trim())
[void]$report.AppendLine("")
$worstRatio = 0.0
$worstError = 0.0
$pgRam = [int64]0
$hostFree = [int64]::MaxValue
$both = $true
foreach ($run in $runs) {
    [void]$report.AppendLine(("RUN {0} users={1}" -f $run.Profile, $run.Users))
    [void]$report.AppendLine(("exitA={0} exitB={1} ready={2} safeguard={3}" -f $run.ExitA, $run.ExitB, $run.Ready, $run.Safeguard))
    [void]$report.AppendLine(("startupMsA={0} startupMsB={1}" -f $run.StartupA, $run.StartupB))
    [void]$report.AppendLine(("workingSet={0} privateBytes={1} cpuMs={2} osThreads={3}" -f (Format-MiB $run.Peaks.WorkingSet), (Format-MiB $run.Peaks.PrivateBytes), $run.Peaks.CpuMs, $run.Peaks.Threads))
    [void]$report.AppendLine(("heap={0} gcCount={1} gcTimeMs={2} jvmThreads={3}" -f (Format-MiB $run.Phase.Heap), $run.Phase.GcCount, $run.Phase.GcTimeMs, $run.Phase.JvmThreads))
    [void]$report.AppendLine(("hikariActive={0} hikariWaiting={1}" -f $run.Phase.HikariActive, $run.Phase.HikariWaiting))
    $deadlocks = -1L
    if ($run.Peaks.DeadlockStart -ge 0 -and $run.Peaks.DeadlockEnd -ge 0) {
        $deadlocks = $run.Peaks.DeadlockEnd - $run.Peaks.DeadlockStart
    }
    $xact = -1L
    if ($run.Peaks.XactStart -ge 0 -and $run.Peaks.XactEnd -ge 0) { $xact = $run.Peaks.XactEnd - $run.Peaks.XactStart }
    [void]$report.AppendLine(("pgActive={0} pgLong={1} pgLocks={2} pgConnections={3} deadlocks={4} xactCommit={5}" -f $run.Peaks.PgActive, $run.Peaks.PgLong, $run.Peaks.PgLocks, $run.Peaks.PgConnections, $deadlocks, $xact))
    [void]$report.AppendLine(("pgCpuPercent={0} pgRam={1} hostFreeMin={2}" -f $run.Peaks.PgCpu.ToString("0.00", $invariant), (Format-MiB $run.Peaks.PgRam), (Format-MiB $run.Peaks.HostFreeMin)))
    [void]$report.AppendLine($run.Summary.Trim())
    [void]$report.AppendLine("")
    $p95 = Get-Numeric (Read-SummaryValue $run.Summary "success.p95Ns")
    $rate = Get-Numeric (Read-SummaryValue $run.Summary "errorRate")
    if ($null -eq $p95 -or $run.ExitA -ne 0 -or ($run.Users -eq 2 -and $run.ExitB -ne 0) -or -not $run.Ready) { $both = $false }
    if ($null -ne $rate -and $rate -gt $worstError) { $worstError = $rate }
    if ($run.Peaks.PgRam -gt $pgRam) { $pgRam = $run.Peaks.PgRam }
    if ($run.Peaks.HostFreeMin -lt $hostFree -and $run.Peaks.HostFreeMin -gt 0) { $hostFree = $run.Peaks.HostFreeMin }
}
foreach ($profile in @("READ", "MIXED")) {
    $one = $runs | Where-Object { $_.Profile -eq $profile -and $_.Users -eq 1 } | Select-Object -First 1
    $two = $runs | Where-Object { $_.Profile -eq $profile -and $_.Users -eq 2 } | Select-Object -First 1
    if (-not $one -or -not $two) { continue }
    $p50 = Format-Ratio (Read-SummaryValue $two.Summary "success.p50Ns") (Read-SummaryValue $one.Summary "success.p50Ns")
    $p95 = Format-Ratio (Read-SummaryValue $two.Summary "success.p95Ns") (Read-SummaryValue $one.Summary "success.p95Ns")
    $throughput = Format-Ratio (Read-SummaryValue $two.Summary "throughputPerSec") (Read-SummaryValue $one.Summary "throughputPerSec")
    [void]$report.AppendLine(("COMPARE {0} twoUserOverOneUser p50={1} p95={2} throughput={3}" -f $profile, $p50, $p95, $throughput))
    $numeric = Get-Numeric $p95
    if ($null -ne $numeric -and $numeric -gt $worstRatio) { $worstRatio = $numeric }
}
if ($hostFree -eq [int64]::MaxValue) { $hostFree = 0 }
$adviceProc = Start-LoadJava @(
    "-Xmx128m", "-jar", $jar, "five-user-advice",
    $worstRatio.ToString("0.0000", $invariant),
    $worstError.ToString("0.0000", $invariant),
    "$pgRam", "$hostFree", $(if ($both) { "true" } else { "false" }))
[void](Wait-Java $adviceProc 60)
$advice = (Get-CapturedText $adviceProc "out").Trim()
[void]$report.AppendLine("fiveUserAdvice=$advice")
[void]$report.AppendLine("fiveUsersStarted=false")
[void]$report.AppendLine("")
[void]$report.AppendLine("INSPECT")
[void]$report.AppendLine($inspectOut.Trim())
$completed = @($runs | Where-Object { $_.Ready -and $_.ExitA -eq 0 -and ($_.Users -eq 1 -or $_.ExitB -eq 0) -and -not $_.Safeguard })
$verdict = "LOAD-007 $dash PARTIAL"
if ($completed.Count -eq 0) { $verdict = "LOAD-007 $dash BLOCKED" }
elseif ($completed.Count -eq 4 -and $inspectOk -and -not $stopAll -and $runs.Count -eq 4) {
    $verdict = "LOAD-007 $dash PERFORMANCE BASELINE COMPLETE"
}
[void]$report.AppendLine("")
[void]$report.AppendLine($verdict)
$text = $report.ToString()
[System.IO.File]::WriteAllText((Join-Path $reportRoot "BASELINE-REPORT.txt"), $text, $utf8)
Write-Host $verdict
if ($verdict -like "*COMPLETE") { exit 0 }
if ($verdict -like "*BLOCKED") { exit 2 }
exit 3
