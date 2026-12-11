# LOAD-009: controlled mixed scaling (read + write) for one to five users.
# Uses LOAD-009 write identifiers with global caps on orders and receipts.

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
$reportRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-009"
$orderCap = 1500
$receiptCap = 1500
$catalogPath = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-007\catalog.txt"
$secretRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\secrets\LOAD-007"
New-Item -ItemType Directory -Force -Path $reportRoot | Out-Null
$invariant = [System.Globalization.CultureInfo]::InvariantCulture
$allActors = @("A", "B", "C", "D", "E")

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

function Get-DatasetCounts {
    $row = Invoke-PgScalar @"
SELECT
 (SELECT count(*) FROM order_management.orders WHERE order_number ~ '^L7-[0-9]{4}$'),
 (SELECT count(*) FROM order_management.orders WHERE order_number ~ '^L7X[AB][0-9]{6}$'),
 (SELECT count(*) FROM order_management.orders
    WHERE order_number !~ '^L7-[0-9]{4}$' AND order_number !~ '^L7X[AB][0-9]{6}$');
"@
    $parts = $row.Split("|")
    return [pscustomobject]@{
        Baseline = [int]$parts[0]
        Mixed = [int]$parts[1]
        Other = [int]$parts[2]
    }
}

function Get-L9Counts {
    $row = Invoke-PgScalar @"
SELECT
 (SELECT count(*) FROM order_management.orders WHERE order_number ~ '^L9X[ABCDE][0-9]{6}$'),
 (SELECT count(*) FROM warehouse.material_references WHERE article ~ '^L9W[ABCDE][0-9]{6}$');
"@
    $parts = $row.Split("|")
    return [pscustomobject]@{
        Orders = [int]$parts[0]
        Receipts = [int]$parts[1]
    }
}

function Get-DbMetrics {
    $row = Invoke-PgScalar @"
SELECT
 pg_database_size('tmp_load_test'),
 (SELECT count(*) FROM order_management.item_specification_lines),
 (SELECT count(*) FROM warehouse.stock_positions WHERE quantity > 0);
"@
    $parts = $row.Split("|")
    return [pscustomobject]@{
        DbBytes = [int64]$parts[0]
        SpecLines = [int64]$parts[1]
        StockPositions = [int64]$parts[2]
    }
}

function Get-CpuCgroupStat {
    $raw = docker exec tmp-load-pg sh -c "cat /sys/fs/cgroup/cpu.stat 2>/dev/null || cat /sys/fs/cgroup/cpu/cpu.stat 2>/dev/null || echo unavailable"
    if ($LASTEXITCODE -ne 0) { return "unavailable" }
    return ([string]$raw).Trim()
}

function Get-GlobalCapCount([string] $kind) {
    $file = Join-Path $reportRoot ("global-" + $kind + "-count.txt")
    if (-not (Test-Path -LiteralPath $file)) { return 0 }
    return [int](Get-Content -LiteralPath $file -Raw).Trim()
}

function Test-MixedCapReached {
    $orders = Get-GlobalCapCount "order"
    $receipts = Get-GlobalCapCount "receipt"
    return [pscustomobject]@{
        Orders = $orders; Receipts = $receipts
        OrderCapHit = ($orders -ge $orderCap); ReceiptCapHit = ($receipts -ge $receiptCap)
        AnyCapHit = ($orders -ge $orderCap -or $receipts -ge $receiptCap)
    }
}

function Get-MeasureWriteSuccess([string] $summary, [string] $op) {
    $calls = Read-SummaryValue $summary ("op." + $op + ".calls")
    $errors = Read-SummaryValue $summary ("op." + $op + ".errors")
    if ([string]::IsNullOrWhiteSpace($calls)) { return 0 }
    $err = 0
    if (-not [string]::IsNullOrWhiteSpace($errors)) { $err = [int]$errors }
    return ([int]$calls) - $err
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
        Actor = ""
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
        if ($safe -match "^(SEED_|PRODUCTION_|READY |STARTUP_|AUTH_|PREFLIGHT_|SYNC_|STOP_|SESSION_|INSPECT_|FREE_DISK|OP_ERROR|LOAD_RUNNER_|PHASE_MARK )") {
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

function New-ResourcePeaks {
    return [pscustomobject]@{
        WorkingSet = [int64]0; WorkingSetSum = [int64]0; PrivateBytes = [int64]0; CpuMs = [int64]0; Threads = 0
        PgActive = 0; PgLong = 0; PgLocks = 0; PgConnections = 0
        DeadlockStart = [int64]-1; DeadlockEnd = [int64]-1
        XactStart = [int64]-1; XactEnd = [int64]-1
        PgRam = [int64]0; PgCpu = 0.0; HostFreeMin = [int64]::MaxValue
        Safeguard = $false; DiskStop = $false
    }
}

function Update-Peaks($peaks, $handles, [int64] $pageBaseline) {
    $sumWs = [int64]0
    foreach ($handle in $handles) {
        if (-not $handle) { continue }
        $sample = Get-ProcessSample $handle.Process.Id
        if (-not $sample) { continue }
        $sumWs += $sample.WorkingSet
        if ($sample.WorkingSet -gt $peaks.WorkingSet) { $peaks.WorkingSet = $sample.WorkingSet }
        if ($sample.PrivateBytes -gt $peaks.PrivateBytes) { $peaks.PrivateBytes = $sample.PrivateBytes }
        if ($sample.CpuMs -gt $peaks.CpuMs) { $peaks.CpuMs = $sample.CpuMs }
        if ($sample.Threads -gt $peaks.Threads) { $peaks.Threads = $sample.Threads }
    }
    if ($sumWs -gt $peaks.WorkingSetSum) { $peaks.WorkingSetSum = $sumWs }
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
    if ($memory.Available -lt (2560L * 1MB)) { $peaks.Safeguard = $true }
    $pageGrowth = $memory.PageUsed - $pageBaseline
    if ($memory.Available -lt (1024L * 1MB) -and $pageGrowth -gt (256L * 1MB)) { $peaks.Safeguard = $true }
    $disk = [int64](Get-PSDrive -Name C).Free
    $peaks.DiskStop = ($disk -lt 1000000000L)
}

function Test-LoadPreconditions {
    $problems = New-Object System.Collections.Generic.List[string]
    if (-not (Test-Path -LiteralPath $catalogPath)) {
        $problems.Add("LOAD-007 catalog is missing")
    }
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

function Invoke-MixedScalingRun([int] $userCount, [int64] $pageBaseline, $l9Before) {
    $actors = $allActors[0..($userCount - 1)]
    $runDir = Join-Path $reportRoot ("runs\MIXED-" + $userCount)
    $sync = Join-Path $runDir "sync"
    New-Item -ItemType Directory -Force -Path $sync | Out-Null
    Get-ChildItem -LiteralPath $sync -Force -ErrorAction SilentlyContinue | Remove-Item -Force
    $handles = New-Object System.Collections.Generic.List[object]
    $readyAll = $true
    foreach ($actor in $actors) {
        $plan = Join-Path $secretRoot ("actor-" + $actor.ToLowerInvariant() + ".plan")
        if (-not (Test-Path -LiteralPath $plan)) {
            throw "Actor plan missing for $actor"
        }
        $handle = Start-LoadJava @(
            "-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar,
            "baseline-session", $plan, "MIXED", $sync, "15000", "45000")
        $handle.Actor = $actor
        if (-not (Wait-Ready (Join-Path $sync "ready-$actor") $handle 180)) {
            $readyAll = $false
            $handles.Add($handle) | Out-Null
            break
        }
        $handles.Add($handle) | Out-Null
    }
    $safeguard = $false
    $peaks = New-ResourcePeaks
    if ($readyAll) {
        $startAt = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() + 500
        Set-Content -LiteralPath (Join-Path $sync "start") -Encoding ascii -Value "$startAt"
        $deadline = (Get-Date).AddSeconds(130)
        while ((Get-Date) -lt $deadline) {
            foreach ($handle in $handles) { Receive-Handle $handle }
            Update-Peaks $peaks $handles $pageBaseline
            if ($peaks.Safeguard -or $peaks.DiskStop) {
                $safeguard = $true
                Set-Content -LiteralPath (Join-Path $sync "abort") -Encoding ascii -Value "safeguard"
                break
            }
            $allDone = $true
            foreach ($handle in $handles) {
                if (-not $handle.Process.HasExited) { $allDone = $false; break }
            }
            if ($allDone) { break }
            Start-Sleep -Seconds 3
        }
    } else {
        Set-Content -LiteralPath (Join-Path $sync "abort") -Encoding ascii -Value "not-ready"
    }
    $exits = @{}
    $combinedOut = ""
    foreach ($handle in $handles) {
        $finished = Wait-Java $handle 30
        $out = Get-CapturedText $handle "out"
        $err = Get-CapturedText $handle "err"
        $utf8 = New-Object System.Text.UTF8Encoding $false
        [System.IO.File]::WriteAllText((Join-Path $runDir ("actor-" + $handle.Actor.ToLowerInvariant() + ".stdout.txt")), $out, $utf8)
        [System.IO.File]::WriteAllText((Join-Path $runDir ("actor-" + $handle.Actor.ToLowerInvariant() + ".stderr.txt")), $err, $utf8)
        $combinedOut += $out + "`n"
        $exits[$handle.Actor] = $(if ($finished) { [int]$handle.Process.ExitCode } else { -1 })
    }
    $samples = @()
    foreach ($actor in $actors) {
        $sample = Join-Path $runDir ("samples-" + $actor + ".txt")
        if (Test-Path -LiteralPath $sample) { $samples += $sample }
    }
    $summary = ""
    if ($samples.Count -gt 0) {
        $summarizer = Start-LoadJava (@("-Xmx256m", "-jar", $jar, "summarize-baseline") + $samples)
        [void](Wait-Java $summarizer 60)
        $summary = Get-CapturedText $summarizer "out"
        $utf8 = New-Object System.Text.UTF8Encoding $false
        [System.IO.File]::WriteAllText((Join-Path $runDir "summary.txt"), $summary, $utf8)
    }
    $phase = Get-PhasePeaks $combinedOut
    $capHit = ($combinedOut -match "STOP_REASON=cap-")
    $l9After = Get-L9Counts
    $dbAfter = Get-DbMetrics
  $createSuccess = Get-MeasureWriteSuccess $summary "create_order"
    $receiptSuccess = Get-MeasureWriteSuccess $summary "receipt"
    $factsPath = Join-Path $runDir "mixed-facts.txt"
    $facts = @(
        "l9_orders_before=$($l9Before.Orders)",
        "l9_orders_after=$($l9After.Orders)",
        "l9_receipts_before=$($l9Before.Receipts)",
        "l9_receipts_after=$($l9After.Receipts)",
        "measure_create_success=$createSuccess",
        "measure_receipt_success=$receiptSuccess"
    )
    Set-Content -LiteralPath $factsPath -Encoding UTF8 -Value $facts
    $inspectProc = Start-LoadJava @("-Xmx256m", "-jar", $jar, "inspect-mixed-scaling", $catalogPath, $factsPath)
    $inspectFinished = Wait-Java $inspectProc 180
    $inspectOut = Get-CapturedText $inspectProc "out"
    $inspectOk = $inspectFinished -and $inspectProc.Process.ExitCode -eq 0 -and ($inspectOut -match "MIXED_INSPECT_OK=true")
    $l7After = Get-DatasetCounts
    $baselineOk = $true
    $exitOk = $true
    foreach ($actor in $actors) {
        if ($exits[$actor] -ne 0) { $exitOk = $false }
    }
    $cpuStat = Get-CpuCgroupStat
    [System.IO.File]::WriteAllText((Join-Path $runDir "cpu.stat.txt"), $cpuStat, $utf8)
    return [pscustomobject]@{
        Users = $userCount; Summary = $summary; Safeguard = $safeguard; Ready = $readyAll
        Exits = $exits; Peaks = $peaks; Phase = $phase; InspectOk = $inspectOk
        InspectOut = $inspectOut; BaselineOk = $baselineOk; L7After = $l7After; ExitOk = $exitOk
        CapHit = $capHit; L9Before = $l9Before; L9After = $l9After; DbAfter = $dbAfter
        CpuStat = $cpuStat; CreateSuccess = $createSuccess; ReceiptSuccess = $receiptSuccess
    }
}

function Get-Numeric([string] $text) {
    if ([string]::IsNullOrWhiteSpace($text) -or $text -eq "n/a") { return $null }
    return [double]::Parse($text, $invariant)
}

$utf8 = New-Object System.Text.UTF8Encoding $false
$gitHead = (git -C $root rev-parse HEAD).Trim()
$gitStatus = (git -C $root status --porcelain).Trim()

$pre = Test-LoadPreconditions
if ($pre.Problems.Count -gt 0) {
    $blocked = "LOAD-009 $dash BLOCKED`r`n" + ($pre.Problems -join "`r`n")
    [System.IO.File]::WriteAllText((Join-Path $reportRoot "MIXED-SCALING-REPORT.txt"), $blocked, $utf8)
    Write-Host $blocked
    exit 2
}

$countsInitial = Get-DatasetCounts
$l9Initial = Get-L9Counts
$dbInitial = Get-DbMetrics
Write-Host ("DATASET baseline={0} mixed={1} other={2} l9={3}" -f $countsInitial.Baseline, $countsInitial.Mixed, $countsInitial.Other, $l9Initial.Orders)

Write-Host "LOAD-009 prepare mixed-scaling actors"
$prepareActors = Start-LoadJava @("-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "prepare-mixed-scaling-actors")
$prepareOk = Wait-Java $prepareActors 600
$prepareOut = Get-CapturedText $prepareActors "out"
[System.IO.File]::WriteAllText((Join-Path $reportRoot "prepare-actors.stdout.txt"), $prepareOut, $utf8)
if (-not $prepareOk -or $prepareActors.Process.ExitCode -ne 0) {
    $blocked = "LOAD-009 $dash BLOCKED`r`nMixed-scaling actor preparation failed."
    [System.IO.File]::WriteAllText((Join-Path $reportRoot "MIXED-SCALING-REPORT.txt"), $blocked, $utf8)
    Write-Host $blocked
    exit 2
}

$pageBaseline = (Get-MemoryStatus).PageUsed
$runs = @()
$stopAll = $false
$capTruncated = $false
$failedInvariants = $false
foreach ($userCount in @(1, 2, 3, 5)) {
    if ($stopAll) { break }
    $cap = Test-MixedCapReached
    if ($cap.AnyCapHit) {
        $capTruncated = $true
        $stopAll = $true
        Write-Host "LOAD-009 cap reached orders=$($cap.Orders) receipts=$($cap.Receipts)"
        break
    }
    Write-Host ("LOAD-009 MIXED users={0}" -f $userCount)
    $l9Before = Get-L9Counts
    $run = Invoke-MixedScalingRun -userCount $userCount -pageBaseline $pageBaseline -l9Before $l9Before
    $runs += $run
    if (-not $run.InspectOk) { $failedInvariants = $true }
    if ($run.CapHit) { $capTruncated = $true }
    if ($run.Safeguard -or -not $run.Ready -or -not $run.ExitOk -or -not $run.InspectOk -or $run.CapHit) {
        $stopAll = $true
    }
}

$report = New-Object System.Text.StringBuilder
[void]$report.AppendLine("LOAD-009 controlled mixed scaling")
[void]$report.AppendLine("gitHead=$gitHead")
[void]$report.AppendLine("gitDirty=$(-not [string]::IsNullOrWhiteSpace($gitStatus))")
[void]$report.AppendLine("profile=MIXED")
[void]$report.AppendLine("writeTrack=LOAD-009")
[void]$report.AppendLine("orderCap=$orderCap")
[void]$report.AppendLine("receiptCap=$receiptCap")
[void]$report.AppendLine("warmupSeconds=15")
[void]$report.AppendLine("measureSeconds=45")
[void]$report.AppendLine("hikariMaximumPoolSize=2")
[void]$report.AppendLine("sessionHeap=-Xmx512m")
[void]$report.AppendLine("userLevels=1,2,3,5")
[void]$report.AppendLine("mixedCycle=8 reads and 2 writes per 10 calls (LOAD-007 order)")
[void]$report.AppendLine("isolationContainer=tmp-load-pg")
[void]$report.AppendLine("isolationDatabase=tmp_load_test")
[void]$report.AppendLine("isolationJdbc=jdbc:postgresql://127.0.0.1:55433/tmp_load_test")
[void]$report.AppendLine("")
[void]$report.AppendLine("DATASET_INITIAL baseline=$($countsInitial.Baseline) mixed=$($countsInitial.Mixed) other=$($countsInitial.Other)")
[void]$report.AppendLine("L9_INITIAL orders=$($l9Initial.Orders) receipts=$($l9Initial.Receipts)")
[void]$report.AppendLine("DB_INITIAL bytes=$($dbInitial.DbBytes) specLines=$($dbInitial.SpecLines) stockPositions=$($dbInitial.StockPositions)")
[void]$report.AppendLine("")
[void]$report.AppendLine("THROUGHPUT_CHART")
foreach ($run in $runs) {
    $tp = Read-SummaryValue $run.Summary "throughputPerSec"
    $readTp = Read-SummaryValue $run.Summary "read.throughputPerSec"
    $writeTp = Read-SummaryValue $run.Summary "write.throughputPerSec"
    [void]$report.AppendLine(("users={0} total={1} read={2} write={3}" -f $run.Users, $tp, $readTp, $writeTp))
}
[void]$report.AppendLine("")

$worstError = 0.0
$pgRam = [int64]0
$hostFree = [int64]::MaxValue

foreach ($run in $runs) {
    [void]$report.AppendLine(("RUN MIXED users={0}" -f $run.Users))
    [void]$report.AppendLine(("ready={0} exitOk={1} safeguard={2} inspectOk={3} capHit={4}" -f $run.Ready, $run.ExitOk, $run.Safeguard, $run.InspectOk, $run.CapHit))
    [void]$report.AppendLine(("l9 orders {0}->{1} receipts {2}->{3} creates={4} receiptsOk={5}" -f $run.L9Before.Orders, $run.L9After.Orders, $run.L9Before.Receipts, $run.L9After.Receipts, $run.CreateSuccess, $run.ReceiptSuccess))
    [void]$report.AppendLine(("dbBytes={0} specLines={1} stockPositions={2}" -f $run.DbAfter.DbBytes, $run.DbAfter.SpecLines, $run.DbAfter.StockPositions))
    [void]$report.AppendLine(("workingSetPeak={0} workingSetSum={1} pgCpu={2} pgRam={3} hostFreeMin={4}" -f (Format-MiB $run.Peaks.WorkingSet), (Format-MiB $run.Peaks.WorkingSetSum), $run.Peaks.PgCpu.ToString("0.00", $invariant), (Format-MiB $run.Peaks.PgRam), (Format-MiB $run.Peaks.HostFreeMin)))
    [void]$report.AppendLine("cpu.stat=" + ($run.CpuStat -replace "`r?`n", ";"))
    [void]$report.AppendLine($run.Summary.Trim())
    [void]$report.AppendLine("INSPECT")
    [void]$report.AppendLine($run.InspectOut.Trim())
    [void]$report.AppendLine("")
    $rate = Get-Numeric (Read-SummaryValue $run.Summary "errorRate")
    if ($null -ne $rate -and $rate -gt $worstError) { $worstError = $rate }
    if ($run.Peaks.PgRam -gt $pgRam) { $pgRam = $run.Peaks.PgRam }
    if ($run.Peaks.HostFreeMin -lt $hostFree -and $run.Peaks.HostFreeMin -gt 0) { $hostFree = $run.Peaks.HostFreeMin }
}

$capFinal = Test-MixedCapReached
[void]$report.AppendLine("GLOBAL_WRITES orders=$($capFinal.Orders) receipts=$($capFinal.Receipts)")
[void]$report.AppendLine("capTruncated=$capTruncated")

$okRuns = @($runs | Where-Object { $_.Ready -and $_.ExitOk -and -not $_.Safeguard -and $_.InspectOk -and -not $_.CapHit })
$verdict = "LOAD-009 $dash PARTIAL"
if ($failedInvariants) { $verdict = "LOAD-009 $dash FAILED INVARIANTS" }
elseif ($okRuns.Count -eq 0) { $verdict = "LOAD-009 $dash BLOCKED" }
elseif ($capTruncated -or $okRuns.Count -lt 4) { $verdict = "LOAD-009 $dash PARTIAL" }
elseif ($okRuns.Count -eq 4) { $verdict = "LOAD-009 $dash MIXED SCALING COMPLETE" }

[void]$report.AppendLine("")
[void]$report.AppendLine($verdict)
$text = $report.ToString()
[System.IO.File]::WriteAllText((Join-Path $reportRoot "MIXED-SCALING-REPORT.txt"), $text, $utf8)
Write-Host $verdict
if ($verdict -like "*COMPLETE") { exit 0 }
if ($verdict -like "*FAILED INVARIANTS") { exit 2 }
if ($verdict -like "*BLOCKED") { exit 4 }
exit 3