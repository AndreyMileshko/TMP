# Three sequential single-user resource profiles. One Java process at a time.
# Reports stay outside git: %LOCALAPPDATA%\TMP-LoadTest\reports\LOAD-004\

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$root = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$jar = Join-Path $root "tmp-load-runner\target\tmp-load-runner-0.1.0-SNAPSHOT.jar"
if (-not (Test-Path -LiteralPath $jar)) {
    throw "Runner jar not found. Build tmp-load-runner first."
}

$reportDir = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-004"
New-Item -ItemType Directory -Force -Path $reportDir | Out-Null
$ackPath = Join-Path $reportDir "idle.ack"

function Hide-SecretText([string] $text) {
    if ([string]::IsNullOrEmpty($text)) {
        return ""
    }
    return [regex]::Replace($text, "(?i)(password|secret|token)\s*[=:]\s*\S+", '$1=[redacted]')
}

function Convert-SizeToBytes([string] $token) {
    $trimmed = $token.Trim()
    if ($trimmed -notmatch "^([0-9]+(?:[.,][0-9]+)?)([KMGT]i?B|B)$") {
        throw "Unparsed size token."
    }
    $number = [double]($matches[1].Replace(",", "."))
    $factor = switch ($matches[2]) {
        "B" { 1 }
        "KiB" { 1024 }
        "MiB" { 1048576 }
        "GiB" { 1073741824 }
        "TiB" { 1099511627776 }
        "KB" { 1000 }
        "MB" { 1000000 }
        "GB" { 1000000000 }
        default { throw "Unknown size unit." }
    }
    return [int64][math]::Round($number * $factor)
}

function Get-DockerMemoryBytes([string] $container) {
    $raw = docker stats --no-stream --format "{{.MemUsage}}" $container
    if ($LASTEXITCODE -ne 0) {
        throw "docker stats failed for $container"
    }
    $parts = ($raw | Out-String).Trim() -split "/"
    if ($parts.Count -lt 2) {
        throw "docker stats returned an unexpected memory line."
    }
    return Convert-SizeToBytes $parts[0].Trim()
}

function Get-WorkingSetSum([string[]] $names) {
    $sum = [int64]0
    foreach ($name in $names) {
        $procs = @(Get-Process -Name $name -ErrorAction SilentlyContinue)
        foreach ($proc in $procs) {
            $sum += [int64]$proc.WorkingSet64
        }
    }
    return $sum
}

function Get-LoadRunnerPids {
    $found = @()
    foreach ($proc in @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe'")) {
        $command = [string]$proc.CommandLine
        if ($command -like "*tmp-load-runner*") {
            $found += [int]$proc.ProcessId
        }
    }
    return $found
}

function Get-RunnerSample([int] $processId) {
    $proc = Get-Process -Id $processId -ErrorAction SilentlyContinue
    if (-not $proc) {
        return $null
    }
    $cpuMs = [int64]0
    if ($null -ne $proc.TotalProcessorTime) {
        $cpuMs = [int64]$proc.TotalProcessorTime.TotalMilliseconds
    }
    return [pscustomobject]@{
        WorkingSet     = [int64]$proc.WorkingSet64
        PeakWorkingSet = [int64]$proc.PeakWorkingSet64
        PrivateBytes   = [int64]$proc.PrivateMemorySize64
        CpuTimeMs      = $cpuMs
        OsThreads      = [int]@($proc.Threads).Count
    }
}

function Convert-MetricLine([string] $line) {
    $map = @{}
    foreach ($part in ($line -split " ")) {
        if ($part -match "^([A-Za-z0-9_]+)=(.*)$") {
            $map[$matches[1]] = $matches[2]
        }
    }
    return $map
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
while ($null -ne ($line = $stream.ReadLine())) {
    $targetQueue.Enqueue($line)
}
'@
    [void]$powershell.AddScript($script).AddArgument($process).AddArgument($queue).AddArgument($useError)
    return @{
        Powershell = $powershell
        Runspace   = $runspace
        Handle     = $powershell.BeginInvoke()
    }
}

function Stop-StreamPump($pump) {
    if (-not $pump) {
        return
    }
    try {
        $pump.Powershell.EndInvoke($pump.Handle) | Out-Null
    } finally {
        $pump.Powershell.Dispose()
        $pump.Runspace.Close()
        $pump.Runspace.Dispose()
    }
}

function Receive-Queue($queue, $processId, $phases, $summary) {
    $line = $null
    while ($queue.TryDequeue([ref]$line)) {
        if ($line.StartsWith("CHECKPOINT ")) {
            try {
                $script:postgresDuring = Get-DockerMemoryBytes "tmp-load-pg"
            } catch {
                $script:postgresDuring = [int64]-1
            }
            New-Item -ItemType File -Force -Path $ackPath | Out-Null
            continue
        }
        if ($line.StartsWith("PHASE_MARK ")) {
            $metric = Convert-MetricLine $line
            $sample = Get-RunnerSample ([int]$processId)
            [void]$phases.Add([pscustomobject]@{
                Phase             = [string]$metric["phase"]
                Pid               = [int]$metric["pid"]
                HeapUsed          = [int64]$metric["heap_used"]
                HeapCommitted     = [int64]$metric["heap_committed"]
                HeapMax           = [int64]$metric["heap_max"]
                NonHeapUsed       = [int64]$metric["nonheap_used"]
                MetaspaceUsed     = [int64]$metric["metaspace_used"]
                JvmThreads        = [int]$metric["jvm_threads"]
                LoadedClasses     = [int]$metric["loaded_classes"]
                GcCount           = [int64]$metric["gc_count"]
                GcTimeMs          = [int64]$metric["gc_time_ms"]
                HikariMax         = [int]$metric["hikari_max"]
                HikariTotal       = [int]$metric["hikari_total"]
                HikariActive      = [int]$metric["hikari_active"]
                HikariIdle        = [int]$metric["hikari_idle"]
                HikariAwaiting    = [int]$metric["hikari_awaiting"]
                PgConnections     = [int]$metric["pg_connections"]
                PgRoleConnections = [int]$metric["pg_role_connections"]
                WorkingSet        = $(if ($sample) { $sample.WorkingSet } else { [int64]-1 })
                PeakWorkingSet    = $(if ($sample) { $sample.PeakWorkingSet } else { [int64]-1 })
                PrivateBytes      = $(if ($sample) { $sample.PrivateBytes } else { [int64]-1 })
                CpuTimeMs         = $(if ($sample) { $sample.CpuTimeMs } else { [int64]-1 })
                OsThreads         = $(if ($sample) { $sample.OsThreads } else { -1 })
            })
            continue
        }
        if ($line -match "^(SESSION_LOGIN|ORDER_ROWS|SPRING_START_MS|AUTH_MS|ORDER_READ_MS|TOTAL_MS|PEAK_HEAP_BYTES)=(.*)$") {
            $summary[$matches[1]] = $matches[2]
        }
    }
}

function Invoke-OneSmoke([int] $runNumber) {
    $existing = @(Get-LoadRunnerPids)
    if ($existing.Count -gt 0) {
        throw "Another tmp-load-runner process is already running."
    }
    if (Test-Path -LiteralPath $ackPath) {
        Remove-Item -LiteralPath $ackPath -Force
    }
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = "java"
    $psi.Arguments = "-jar `"$jar`" smoke"
    $psi.WorkingDirectory = $root
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $psi
    [void]$process.Start()
    $outQueue = New-Object System.Collections.Concurrent.ConcurrentQueue[object]
    $errQueue = New-Object System.Collections.Concurrent.ConcurrentQueue[object]
    $outPump = Start-StreamPump $process $outQueue $false
    $errPump = Start-StreamPump $process $errQueue $true
    $phases = New-Object System.Collections.Generic.List[object]
    $summary = @{}
    $script:postgresDuring = [int64]-1
    try {
        while (-not $process.HasExited) {
            Receive-Queue $outQueue $process.Id $phases $summary
            Start-Sleep -Milliseconds 40
        }
        $process.WaitForExit()
        Stop-StreamPump $outPump
        Stop-StreamPump $errPump
        $outPump = $null
        $errPump = $null
        Receive-Queue $outQueue $process.Id $phases $summary
    } finally {
        Stop-StreamPump $outPump
        Stop-StreamPump $errPump
        if (-not $process.HasExited) {
            $process.Kill()
            $process.WaitForExit()
        }
    }
    $errors = New-Object System.Collections.Generic.List[string]
    $errLine = $null
    while ($errQueue.TryDequeue([ref]$errLine)) {
        [void]$errors.Add((Hide-SecretText $errLine))
    }
    $stdoutPath = Join-Path $reportDir ("run-{0}.stdout.txt" -f $runNumber)
    $stderrPath = Join-Path $reportDir ("run-{0}.stderr.txt" -f $runNumber)
    $phaseText = ($phases | ForEach-Object { $_.Phase }) -join ","
    Set-Content -LiteralPath $stdoutPath -Encoding UTF8 -Value @(
        "RUN=$runNumber",
        "EXIT=$($process.ExitCode)",
        "PHASES=$phaseText"
    )
    Set-Content -LiteralPath $stderrPath -Encoding UTF8 -Value @($errors)
    $cpuExit = [int64][math]::Round($process.TotalProcessorTime.TotalMilliseconds)
    $pgDuring = [int64]-1
    if ($null -ne $script:postgresDuring) {
        $pgDuring = [int64](@($script:postgresDuring)[-1])
    }
    $errorText = ""
    if ($errors.Count -gt 0) {
        $errorText = Hide-SecretText ([string]::Join(" | ", $errors.ToArray()))
    }
    return [pscustomobject]@{
        Run            = $runNumber
        ExitCode       = [int]$process.ExitCode
        Phases         = @($phases.ToArray())
        Summary        = $summary
        ErrorText      = $errorText
        CpuAtExitMs    = $cpuExit
        PostgresDuring = $pgDuring
    }
}

function Get-AvailablePhysicalBytes {
    if (-not ("MemoryStatusEx" -as [type])) {
        Add-Type @"
using System;
using System.Runtime.InteropServices;
public class MemoryStatusEx {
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
    $status = New-Object MemoryStatusEx+Status
    $status.dwLength = [System.Runtime.InteropServices.Marshal]::SizeOf($status)
    $ok = [MemoryStatusEx]::GlobalMemoryStatusEx([ref]$status)
    if (-not $ok) {
        throw "GlobalMemoryStatusEx failed"
    }
    return [int64]$status.ullAvailPhys
}

function Get-Average([long[]] $values) {
    if ($values.Count -eq 0) {
        return 0
    }
    $sum = [int64]0
    foreach ($value in $values) { $sum += $value }
    return [int64]($sum / $values.Count)
}

function Format-MiB([int64] $bytes) {
    if ($bytes -lt 0) {
        return "UNKNOWN"
    }
    return ("{0:N1} MiB" -f ($bytes / 1MB))
}

$beforeStage5 = (docker inspect --format "{{.State.Status}}|{{.State.FinishedAt}}" tmp-stage5-pg).Trim()
$beforeLoad = (docker inspect --format "{{.State.Status}}|{{.HostConfig.Memory}}|{{.HostConfig.NanoCpus}}|{{.HostConfig.RestartPolicy.Name}}|{{json .HostConfig.PortBindings}}" tmp-load-pg).Trim()
$postgresIdle = Get-DockerMemoryBytes "tmp-load-pg"
$availableBytes = Get-AvailablePhysicalBytes
$totalBytes = [int64](Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory
$cursorBytes = Get-WorkingSetSum @("Cursor")
$dockerBytes = Get-WorkingSetSum @(
    "Docker Desktop", "com.docker.backend", "com.docker.build", "docker", "vmmem", "vmmemWSL")
$maxConnections = [int](docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c "SHOW max_connections;").Trim()
$reservedConnections = [int](docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c "SHOW superuser_reserved_connections;").Trim()
$postgresLimit = [int64](($beforeLoad -split "\|")[1])

$env:TMP_LOAD_IDLE_ACK = $ackPath
$runs = @()
$failed = $false
foreach ($number in 1, 2, 3) {
    $run = Invoke-OneSmoke $number
    $runs += $run
    if ($run.ExitCode -ne 0 -or $run.Phases.Count -ne 4) {
        $failed = $true
        break
    }
}

$afterStage5 = (docker inspect --format "{{.State.Status}}|{{.State.FinishedAt}}" tmp-stage5-pg).Trim()
$afterLoad = (docker inspect --format "{{.State.Status}}|{{.HostConfig.Memory}}|{{.HostConfig.NanoCpus}}|{{.HostConfig.RestartPolicy.Name}}|{{json .HostConfig.PortBindings}}" tmp-load-pg).Trim()
$flyway = (docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c "SELECT current_database() || '|' || count(*) FILTER (WHERE success) || '|' || count(*) FILTER (WHERE NOT success) FROM public.flyway_schema_history;").Trim()

$successful = @($runs | Where-Object { $_.ExitCode -eq 0 -and $_.Phases.Count -eq 4 })
$peakWorkingSet = [int64]0
$peakPrivate = [int64]0
$postgresWithRunner = [int64]-1
foreach ($run in $successful) {
    foreach ($phase in $run.Phases) {
        if ($phase.PeakWorkingSet -gt $peakWorkingSet) { $peakWorkingSet = $phase.PeakWorkingSet }
        if ($phase.PrivateBytes -gt $peakPrivate) { $peakPrivate = $phase.PrivateBytes }
    }
    if ($run.PostgresDuring -gt $postgresWithRunner) { $postgresWithRunner = $run.PostgresDuring }
}
$orderRows = 0
if ($successful.Count -gt 0) {
    $orderRows = [int]($successful | ForEach-Object { [int]$_.Summary["ORDER_ROWS"] } | Measure-Object -Maximum).Maximum
}

$profilePath = Join-Path $reportDir "capacity-input.txt"
@(
    "peak_working_set_bytes=$peakWorkingSet",
    "available_physical_bytes=$availableBytes",
    "total_physical_bytes=$totalBytes",
    "cursor_working_set_bytes=$cursorBytes",
    "docker_host_working_set_bytes=$dockerBytes",
    "postgres_idle_bytes=$postgresIdle",
    "postgres_with_runner_bytes=$postgresWithRunner",
    "postgres_limit_bytes=$postgresLimit",
    "max_connections=$maxConnections",
    "superuser_reserved_connections=$reservedConnections",
    "hikari_max_pool=2",
    "order_rows=$orderRows"
) | Set-Content -LiteralPath $profilePath -Encoding UTF8

$estimateText = ""
if (-not $failed -and $successful.Count -eq 3 -and $peakWorkingSet -gt 0) {
    $estimateText = java -jar $jar estimate $profilePath
    if ($LASTEXITCODE -ne 0) {
        $failed = $true
    }
}
$estimate = @{}
foreach ($line in ($estimateText -split "`r?`n")) {
    if ($line -match "^([A-Z0-9_]+)=(.*)$") {
        $estimate[$matches[1]] = $matches[2].Trim()
    }
}

$rows = @()
foreach ($run in $runs) {
    $idle = $run.Phases | Where-Object { $_.Phase -eq "after_idle" } | Select-Object -First 1
    $rows += [pscustomobject]@{
        run                = $run.Run
        exit_code          = $run.ExitCode
        spring_ms          = $run.Summary["SPRING_START_MS"]
        auth_ms            = $run.Summary["AUTH_MS"]
        order_read_ms      = $run.Summary["ORDER_READ_MS"]
        total_ms           = $run.Summary["TOTAL_MS"]
        order_rows         = $run.Summary["ORDER_ROWS"]
        session_login      = $run.Summary["SESSION_LOGIN"]
        peak_heap_bytes    = $run.Summary["PEAK_HEAP_BYTES"]
        heap_used_idle     = $(if ($idle) { $idle.HeapUsed } else { $null })
        heap_committed_idle = $(if ($idle) { $idle.HeapCommitted } else { $null })
        heap_max_idle      = $(if ($idle) { $idle.HeapMax } else { $null })
        working_set_idle   = $(if ($idle) { $idle.WorkingSet } else { $null })
        peak_working_set   = $(if ($idle) { $idle.PeakWorkingSet } else { $null })
        private_bytes_idle = $(if ($idle) { $idle.PrivateBytes } else { $null })
        cpu_ms             = $run.CpuAtExitMs
        pg_connections     = $(if ($idle) { $idle.PgConnections } else { $null })
        hikari_total       = $(if ($idle) { $idle.HikariTotal } else { $null })
        hikari_active      = $(if ($idle) { $idle.HikariActive } else { $null })
        hikari_idle        = $(if ($idle) { $idle.HikariIdle } else { $null })
        error              = $run.ErrorText
        phases             = $run.Phases
    }
}

$jsonPath = Join-Path $reportDir "metrics.json"
$csvPath = Join-Path $reportDir "runs.csv"
$mdPath = Join-Path $reportDir "LOAD-004.md"
$payload = [pscustomobject]@{
    generated_utc = [datetime]::UtcNow.ToString("o")
    database      = "tmp_load_test"
    runs          = $rows
    host          = [pscustomobject]@{
        total_physical_bytes        = $totalBytes
        available_physical_bytes    = $availableBytes
        cursor_working_set_bytes    = $cursorBytes
        docker_host_working_set_bytes = $dockerBytes
    }
    postgres      = [pscustomobject]@{
        idle_bytes            = $postgresIdle
        with_runner_bytes     = $postgresWithRunner
        limit_bytes           = $postgresLimit
        max_connections       = $maxConnections
        superuser_reserved    = $reservedConnections
    }
    isolation     = [pscustomobject]@{
        stage5_before = $beforeStage5
        stage5_after  = $afterStage5
        load_before   = $beforeLoad
        load_after    = $afterLoad
        flyway        = $flyway
    }
    estimate      = $estimate
}
$payload | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $jsonPath -Encoding UTF8
$rows | Select-Object run, exit_code, spring_ms, auth_ms, order_read_ms, total_ms, order_rows, peak_heap_bytes, heap_used_idle, working_set_idle, peak_working_set, private_bytes_idle, cpu_ms, pg_connections, hikari_total, hikari_active, hikari_idle, error |
    Export-Csv -LiteralPath $csvPath -NoTypeInformation -Encoding UTF8

$md = New-Object System.Text.StringBuilder
[void]$md.AppendLine("# LOAD-004 resource profile")
[void]$md.AppendLine("")
[void]$md.AppendLine("One Java process at a time. Empty order list means the numbers are the baseline cost of the Spring context, not query performance under a working data set.")
[void]$md.AppendLine("")
[void]$md.AppendLine("| Run | Spring ms | Auth ms | Order read ms | Total ms | Rows | Peak WS | Private bytes | Heap used | PG conn | Hikari total | Exit |")
[void]$md.AppendLine("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
foreach ($row in $rows) {
    [void]$md.AppendLine(("| {0} | {1} | {2} | {3} | {4} | {5} | {6} | {7} | {8} | {9} | {10} | {11} |" -f `
        $row.run, $row.spring_ms, $row.auth_ms, $row.order_read_ms, $row.total_ms, $row.order_rows, `
        (Format-MiB ([int64]$row.peak_working_set)), (Format-MiB ([int64]$row.private_bytes_idle)), `
        (Format-MiB ([int64]$row.heap_used_idle)), $row.pg_connections, $row.hikari_total, $row.exit_code))
}
if ($successful.Count -gt 0) {
    $springVals = @($successful | ForEach-Object { [int64]$_.Summary["SPRING_START_MS"] })
    $authVals = @($successful | ForEach-Object { [int64]$_.Summary["AUTH_MS"] })
    $readVals = @($successful | ForEach-Object { [int64]$_.Summary["ORDER_READ_MS"] })
    $totalVals = @($successful | ForEach-Object { [int64]$_.Summary["TOTAL_MS"] })
    [void]$md.AppendLine("")
    [void]$md.AppendLine(("Spring ms min/avg/max: {0} / {1} / {2}." -f ($springVals | Measure-Object -Minimum).Minimum, (Get-Average $springVals), ($springVals | Measure-Object -Maximum).Maximum))
    [void]$md.AppendLine(("Auth ms min/avg/max: {0} / {1} / {2}." -f ($authVals | Measure-Object -Minimum).Minimum, (Get-Average $authVals), ($authVals | Measure-Object -Maximum).Maximum))
    [void]$md.AppendLine(("Order read ms min/avg/max: {0} / {1} / {2}." -f ($readVals | Measure-Object -Minimum).Minimum, (Get-Average $readVals), ($readVals | Measure-Object -Maximum).Maximum))
    [void]$md.AppendLine(("Total ms min/avg/max: {0} / {1} / {2}." -f ($totalVals | Measure-Object -Minimum).Minimum, (Get-Average $totalVals), ($totalVals | Measure-Object -Maximum).Maximum))
    [void]$md.AppendLine("")
    [void]$md.AppendLine("| Phase | Heap used | Working set | Private bytes | JVM threads | GC count | GC ms | Hikari total/active/idle | PG connections |")
    [void]$md.AppendLine("| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |")
    foreach ($phaseName in @("after_spring", "after_auth", "after_order_read", "after_idle")) {
        $phaseRows = @($successful | ForEach-Object { $_.Phases | Where-Object { $_.Phase -eq $phaseName } })
        $heap = Get-Average @($phaseRows | ForEach-Object { [int64]$_.HeapUsed })
        $ws = Get-Average @($phaseRows | ForEach-Object { [int64]$_.WorkingSet })
        $priv = Get-Average @($phaseRows | ForEach-Object { [int64]$_.PrivateBytes })
        $threads = Get-Average @($phaseRows | ForEach-Object { [int64]$_.JvmThreads })
        $gcCount = Get-Average @($phaseRows | ForEach-Object { [int64]$_.GcCount })
        $gcMs = Get-Average @($phaseRows | ForEach-Object { [int64]$_.GcTimeMs })
        $hikari = Get-Average @($phaseRows | ForEach-Object { [int64]$_.HikariTotal })
        $active = Get-Average @($phaseRows | ForEach-Object { [int64]$_.HikariActive })
        $idleConn = Get-Average @($phaseRows | ForEach-Object { [int64]$_.HikariIdle })
        $pg = Get-Average @($phaseRows | ForEach-Object { [int64]$_.PgConnections })
        [void]$md.AppendLine(("| {0} | {1} | {2} | {3} | {4} | {5} | {6} | {7}/{8}/{9} | {10} |" -f `
            $phaseName, (Format-MiB $heap), (Format-MiB $ws), (Format-MiB $priv), $threads, $gcCount, $gcMs, $hikari, $active, $idleConn, $pg))
    }
}
[void]$md.AppendLine("")
[void]$md.AppendLine("Peak working set across runs: $(Format-MiB $peakWorkingSet). Maximum sampled private bytes: $(Format-MiB $peakPrivate).")
[void]$md.AppendLine("Windows available memory before the runs: $(Format-MiB $availableBytes) of $(Format-MiB $totalBytes).")
[void]$md.AppendLine("Cursor working set: $(Format-MiB $cursorBytes). Docker-related working set: $(Format-MiB $dockerBytes). These are already outside available memory and are not subtracted again.")
[void]$md.AppendLine("PostgreSQL container idle: $(Format-MiB $postgresIdle). During a runner: $(Format-MiB $postgresWithRunner). Limit: $(Format-MiB $postgresLimit).")
[void]$md.AppendLine("Safety reserve held back from available memory: $(Format-MiB $([int64]2684354560)).")
[void]$md.AppendLine("")
[void]$md.AppendLine("Heap, working set, and private bytes are different counters and are not added together. The RAM ceiling uses peak working set only.")
[void]$md.AppendLine("")
if ($estimate.Count -gt 0) {
    [void]$md.AppendLine("Usable memory after reserve: $(Format-MiB ([int64]$estimate['USABLE_BYTES'])).")
    [void]$md.AppendLine("Upper bound by RAM: $($estimate['RAM_UPPER']). Upper bound by connections: $($estimate['CONN_UPPER']). Upper bound by container memory: $($estimate['PG_RAM_UPPER']). Combined ceiling: $($estimate['PROCESS_UPPER']).")
    [void]$md.AppendLine("Level 2: $($estimate['LEVEL_2']). Level 5: $($estimate['LEVEL_5']). Level 10: $($estimate['LEVEL_10']). Level 20: $($estimate['LEVEL_20']). Level 30: $($estimate['LEVEL_30']).")
    [void]$md.AppendLine("Recommended LOAD-005 process count: $($estimate['RECOMMENDED']). Levels above 5 stay unrecommended until several processes are measured together.")
    if ($estimate["BASELINE_CONTEXT"] -eq "true") {
        [void]$md.AppendLine("Order rows were 0. This profile does not describe query cost under a populated worklist.")
    }
}
[void]$md.AppendLine("")
[void]$md.AppendLine("Isolation: tmp-stage5-pg before=$beforeStage5 after=$afterStage5. tmp-load-pg limits unchanged=$($beforeLoad -eq $afterLoad). Flyway check: $flyway.")
if ($failed -or $beforeStage5 -ne $afterStage5 -or $beforeLoad -ne $afterLoad -or $flyway -ne "tmp_load_test|59|0") {
    [void]$md.AppendLine("")
    [void]$md.AppendLine("VERDICT: LOAD-004 - BLOCKED")
    $failed = $true
} else {
    [void]$md.AppendLine("")
    [void]$md.AppendLine("VERDICT: LOAD-004 - RESOURCE PROFILE COMPLETE")
}
Set-Content -LiteralPath $mdPath -Encoding UTF8 -Value $md.ToString()
if (Test-Path -LiteralPath $ackPath) {
    Remove-Item -LiteralPath $ackPath -Force
}
Remove-Item Env:TMP_LOAD_IDLE_ACK -ErrorAction SilentlyContinue
if ($failed) {
    exit 1
}
exit 0
