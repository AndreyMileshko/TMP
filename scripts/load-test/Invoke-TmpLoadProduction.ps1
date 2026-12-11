# LOAD-006: three short Production concurrency scenarios.
# Two Java processes at a time, after a single-user -Xmx512m smoke.
# Does not change product JVM settings, PostgreSQL limits, or any container.

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$root = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$jar = Join-Path $root "tmp-load-runner\target\tmp-load-runner-0.1.0-SNAPSHOT.jar"
if (-not (Test-Path -LiteralPath $jar)) {
    throw "Runner jar not found. Build tmp-load-runner first."
}

$reportRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-006"
New-Item -ItemType Directory -Force -Path $reportRoot | Out-Null

$forbiddenEnv = @(
    "SPRING_DATASOURCE_URL",
    "SPRING_DATASOURCE_USERNAME",
    "SPRING_DATASOURCE_PASSWORD",
    "SPRING_PROFILES_ACTIVE",
    "SPRING_PROFILES_INCLUDE",
    "SPRING_CONFIG_LOCATION",
    "SPRING_CONFIG_ADDITIONAL_LOCATION",
    "TMP_DB_URL",
    "TMP_DB_USERNAME",
    "TMP_DB_PASSWORD",
    "TMP_PROFILE",
    "TMP_LOAD_IDLE_ACK"
)

function Hide-SecretText([string] $text) {
    if ([string]::IsNullOrEmpty($text)) {
        return ""
    }
    return [regex]::Replace($text, "(?i)(password|activation|secret)\s*[=:]\s*\S+", '$1=[redacted]')
}

function Format-MiB([int64] $bytes) {
    if ($bytes -lt 0) { return "UNKNOWN" }
    return ("{0:N1} MiB" -f ($bytes / 1MB))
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
    return [pscustomobject]@{
        Available = [int64]$status.ullAvailPhys
        PageUsed  = $pageUsed
    }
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

function Invoke-PgScalar([string] $sql) {
    $raw = docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c $sql
    if ($LASTEXITCODE -ne 0) {
        throw "Read-only psql failed."
    }
    return ([string]$raw).Trim()
}

function Get-DockerIdentity([string] $container) {
    $raw = docker inspect $container --format "{{.Id}}|{{.State.Status}}|{{.State.FinishedAt}}|{{.HostConfig.Memory}}|{{.HostConfig.NanoCpus}}"
    if ($LASTEXITCODE -ne 0) {
        return "UNAVAILABLE"
    }
    return ([string]$raw).Trim()
}

function Read-KeyFile([string] $path) {
    $map = @{}
    if (-not (Test-Path -LiteralPath $path)) { return $map }
    foreach ($line in Get-Content -LiteralPath $path -Encoding UTF8) {
        $text = $line.Trim()
        if ($text -eq "" -or $text.StartsWith("#")) { continue }
        $idx = $text.IndexOf("=")
        if ($idx -lt 1) { continue }
        $map[$text.Substring(0, $idx).Trim()] = $text.Substring($idx + 1).Trim()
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
    if (-not $pump) { return }
    try { $pump.Powershell.EndInvoke($pump.Handle) | Out-Null }
    finally {
        $pump.Powershell.Dispose()
        $pump.Runspace.Close()
        $pump.Runspace.Dispose()
    }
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
    $stdout = New-Object System.Collections.Concurrent.ConcurrentQueue[object]
    $stderr = New-Object System.Collections.Concurrent.ConcurrentQueue[object]
    return [pscustomobject]@{
        Process = $process
        Stdout  = $stdout
        Stderr  = $stderr
        OutPump = (Start-StreamPump $process $stdout $false)
        ErrPump = (Start-StreamPump $process $stderr $true)
    }
}

function Stop-LoadJava($handle) {
    if (-not $handle) { return }
    try {
        if (-not $handle.Process.HasExited) {
            $handle.Process.Kill()
            $handle.Process.WaitForExit(15000) | Out-Null
        }
    } catch {
        # The process may already have exited between the check and Kill.
    }
    Stop-StreamPump $handle.OutPump
    Stop-StreamPump $handle.ErrPump
    $handle.OutPump = $null
    $handle.ErrPump = $null
}

function Get-QueueText($queue) {
    $lines = New-Object System.Collections.Generic.List[string]
    $line = $null
    while ($queue.TryDequeue([ref]$line)) {
        [void]$lines.Add((Hide-SecretText ([string]$line)))
    }
    return ($lines -join "`n")
}

function Wait-LoadExit($handle, [int] $timeoutSeconds) {
    if (-not $handle.Process.WaitForExit($timeoutSeconds * 1000)) {
        Stop-LoadJava $handle
        return $false
    }
    Stop-StreamPump $handle.OutPump
    Stop-StreamPump $handle.ErrPump
    $handle.OutPump = $null
    $handle.ErrPump = $null
    return $true
}

function Get-ProcessSample([int] $processId) {
    $proc = Get-Process -Id $processId -ErrorAction SilentlyContinue
    if (-not $proc) { return $null }
    $cpu = [int64]0
    if ($null -ne $proc.TotalProcessorTime) {
        $cpu = [int64]$proc.TotalProcessorTime.TotalMilliseconds
    }
    return [pscustomobject]@{
        WorkingSet     = [int64]$proc.WorkingSet64
        PeakWorkingSet = [int64]$proc.PeakWorkingSet64
        PrivateBytes   = [int64]$proc.PrivateMemorySize64
        CpuMs          = $cpu
    }
}

function Invoke-Attempt([string] $scenario, [string] $runId, [int64] $pageBaseline) {
    $runDir = Join-Path $reportRoot $runId
    New-Item -ItemType Directory -Force -Path $runDir | Out-Null
    $existing = @(Get-LoadRunnerPids)
    if ($existing.Count -gt 0) {
        throw "A tmp-load-runner process is already running."
    }
    $memory = Get-MemoryStatus
    if ($memory.Available -lt (2560L * 1MB)) {
        return [pscustomobject]@{
            Scenario = $scenario; RunId = $runId; Verdict = "BLOCKED"; Reason = "available memory below 2560 MiB"
            Overlap = $false; OutcomeA = ""; OutcomeB = ""; ClassA = ""; ClassB = ""
            StartA = 0; EndA = 0; StartB = 0; EndB = 0; DocA = ""; DocB = ""
            Available = ""; InTransit = ""; PeakWsA = 0; PeakWsB = 0; PeakPrivateA = 0; PeakPrivateB = 0
            CpuA = 0; CpuB = 0; CpuPercent = -1; PgMax = -1; LockWaits = -1; DeadlockDelta = -1
            Idle = -1; UserRefA = ""; UserRefB = ""
            ItemStatus = ""; ReleasedQty = ""; PostedReleases = ""; PostedCancellations = ""
            RequirementStatus = ""; Coverage = ""; ConsumptionQty = ""
        }
    }

    $prepare = Start-LoadJava @(
        "-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "prepare-production", $scenario, $runId)
    $prepareOk = Wait-LoadExit $prepare 240
    $prepareOut = Get-QueueText $prepare.Stdout
    $prepareErr = Get-QueueText $prepare.Stderr
    Set-Content -LiteralPath (Join-Path $runDir "prepare.stdout.txt") -Encoding UTF8 -Value $prepareOut
    Set-Content -LiteralPath (Join-Path $runDir "prepare.stderr.txt") -Encoding UTF8 -Value $prepareErr
    if (-not $prepareOk -or $prepare.Process.ExitCode -ne 0) {
        return [pscustomobject]@{
            Scenario = $scenario; RunId = $runId; Verdict = "TECHNICAL"; Reason = "fixture preparation failed"
            Overlap = $false; OutcomeA = ""; OutcomeB = ""; ClassA = ""; ClassB = ""
            StartA = 0; EndA = 0; StartB = 0; EndB = 0; DocA = ""; DocB = ""
            Available = ""; InTransit = ""; PeakWsA = 0; PeakWsB = 0; PeakPrivateA = 0; PeakPrivateB = 0
            CpuA = 0; CpuB = 0; CpuPercent = -1; PgMax = -1; LockWaits = -1; DeadlockDelta = -1
            Idle = -1; UserRefA = ""; UserRefB = ""
            ItemStatus = ""; ReleasedQty = ""; PostedReleases = ""; PostedCancellations = ""
            RequirementStatus = ""; Coverage = ""; ConsumptionQty = ""
        }
    }

    $manifest = Read-KeyFile (Join-Path $runDir "manifest.txt")
    $sync = Join-Path $runDir "sync"
    $secretA = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\secrets\LOAD-006\$runId\actor-a.plan"
    $secretB = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\secrets\LOAD-006\$runId\actor-b.plan"
    $deadlocksBefore = [int64](Invoke-PgScalar "SELECT deadlocks FROM pg_stat_database WHERE datname = current_database()")
    $actorA = Start-LoadJava @("-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "concurrent-production", $secretA)
    $readyA = Join-Path $sync "ready-A"
    $aReady = $false
    $readyDeadline = (Get-Date).AddSeconds(180)
    while ((Get-Date) -lt $readyDeadline) {
        if (Test-Path -LiteralPath $readyA) { $aReady = $true; break }
        if ($actorA.Process.HasExited) { break }
        Start-Sleep -Milliseconds 200
    }
    $actorB = $null
    $bReady = $false
    if ($aReady) {
        $actorB = Start-LoadJava @("-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "concurrent-production", $secretB)
        $readyB = Join-Path $sync "ready-B"
        $readyDeadline = (Get-Date).AddSeconds(180)
        while ((Get-Date) -lt $readyDeadline) {
            if (Test-Path -LiteralPath $readyB) { $bReady = $true; break }
            if ($actorB.Process.HasExited) { break }
            Start-Sleep -Milliseconds 200
        }
    }
    $timedOut = $false
    $pgMax = 0
    $lockMax = 0
    $cpuMax = -1
    $peakPrivateA = [int64]0
    $peakPrivateB = [int64]0
    $peakWsA = [int64]0
    $peakWsB = [int64]0
    $cpuA = [int64]0
    $cpuB = [int64]0
    if ($aReady -and $bReady) {
        $startAt = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() + 250
        Set-Content -LiteralPath (Join-Path $sync "start") -Encoding ascii -Value $startAt
        $opDeadline = (Get-Date).AddSeconds(90)
        while ((Get-Date) -lt $opDeadline) {
            $sampleA = Get-ProcessSample $actorA.Process.Id
            $sampleB = Get-ProcessSample $actorB.Process.Id
            if ($sampleA) {
                if ($sampleA.PrivateBytes -gt $peakPrivateA) { $peakPrivateA = $sampleA.PrivateBytes }
                if ($sampleA.PeakWorkingSet -gt $peakWsA) { $peakWsA = $sampleA.PeakWorkingSet }
                if ($sampleA.CpuMs -gt $cpuA) { $cpuA = $sampleA.CpuMs }
            }
            if ($sampleB) {
                if ($sampleB.PrivateBytes -gt $peakPrivateB) { $peakPrivateB = $sampleB.PrivateBytes }
                if ($sampleB.PeakWorkingSet -gt $peakWsB) { $peakWsB = $sampleB.PeakWorkingSet }
                if ($sampleB.CpuMs -gt $cpuB) { $cpuB = $sampleB.CpuMs }
            }
            try {
                $connections = [int](Invoke-PgScalar "SELECT count(*) FROM pg_stat_activity WHERE datname = 'tmp_load_test'")
                $locks = [int](Invoke-PgScalar "SELECT count(*) FROM pg_stat_activity WHERE datname = 'tmp_load_test' AND wait_event_type = 'Lock'")
                if ($connections -gt $pgMax) { $pgMax = $connections }
                if ($locks -gt $lockMax) { $lockMax = $locks }
            } catch {
                $pgMax = -1
            }
            try {
                $cpu = [int](Get-CimInstance Win32_PerfFormattedData_PerfOS_Processor -Filter "Name='_Total'").PercentProcessorTime
                if ($cpu -gt $cpuMax) { $cpuMax = $cpu }
            } catch {
                $cpuMax = -1
            }
            $nowMemory = Get-MemoryStatus
            $pageGrowth = $nowMemory.PageUsed - $pageBaseline
            if ($nowMemory.Available -lt (1024L * 1MB) -or $pageGrowth -gt (512L * 1MB)) {
                $timedOut = $true
                break
            }
            $resultA = Test-Path -LiteralPath (Join-Path $sync "result-A")
            $resultB = Test-Path -LiteralPath (Join-Path $sync "result-B")
            if ($resultA -and $resultB -and $actorA.Process.HasExited -and $actorB.Process.HasExited) { break }
            if ($actorA.Process.HasExited -and -not $resultA) { break }
            if ($actorB.Process.HasExited -and -not $resultB) { break }
            Start-Sleep -Milliseconds 200
        }
        $resultA = Test-Path -LiteralPath (Join-Path $sync "result-A")
        $resultB = Test-Path -LiteralPath (Join-Path $sync "result-B")
        if (-not $resultA -or -not $resultB) { $timedOut = $true }
    } else {
        $timedOut = $true
        Set-Content -LiteralPath (Join-Path $sync "abort") -Encoding ascii -Value "abort"
    }

    $finalA = Get-ProcessSample $actorA.Process.Id
    $finalB = $null
    if ($actorB) { $finalB = Get-ProcessSample $actorB.Process.Id }
    if ($finalA) {
        if ($finalA.PeakWorkingSet -gt $peakWsA) { $peakWsA = $finalA.PeakWorkingSet }
        if ($finalA.PrivateBytes -gt $peakPrivateA) { $peakPrivateA = $finalA.PrivateBytes }
        if ($finalA.CpuMs -gt $cpuA) { $cpuA = $finalA.CpuMs }
    }
    if ($finalB) {
        if ($finalB.PeakWorkingSet -gt $peakWsB) { $peakWsB = $finalB.PeakWorkingSet }
        if ($finalB.PrivateBytes -gt $peakPrivateB) { $peakPrivateB = $finalB.PrivateBytes }
        if ($finalB.CpuMs -gt $cpuB) { $cpuB = $finalB.CpuMs }
    }
    Stop-LoadJava $actorA
    Stop-LoadJava $actorB
    $outA = ""
    $errA = ""
    $outB = ""
    $errB = ""
    if ($actorA) {
        $outA = Get-QueueText $actorA.Stdout
        $errA = Get-QueueText $actorA.Stderr
    }
    if ($actorB) {
        $outB = Get-QueueText $actorB.Stdout
        $errB = Get-QueueText $actorB.Stderr
    }
    Set-Content -LiteralPath (Join-Path $runDir "actor-a.stdout.txt") -Encoding UTF8 -Value $outA
    Set-Content -LiteralPath (Join-Path $runDir "actor-a.stderr.txt") -Encoding UTF8 -Value $errA
    Set-Content -LiteralPath (Join-Path $runDir "actor-b.stdout.txt") -Encoding UTF8 -Value $outB
    Set-Content -LiteralPath (Join-Path $runDir "actor-b.stderr.txt") -Encoding UTF8 -Value $errB

    $left = Read-KeyFile (Join-Path $sync "result-A")
    $right = Read-KeyFile (Join-Path $sync "result-B")
    $outcomeA = $(if ($left.ContainsKey("outcome")) { $left["outcome"] } else { "TECHNICAL" })
    $outcomeB = $(if ($right.ContainsKey("outcome")) { $right["outcome"] } else { "TECHNICAL" })
    $facts = @(
        "outcomeA=$outcomeA",
        "outcomeB=$outcomeB",
        "startA=$(if ($left.ContainsKey('startMillis')) { $left['startMillis'] } else { '0' })",
        "endA=$(if ($left.ContainsKey('endMillis')) { $left['endMillis'] } else { '0' })",
        "startB=$(if ($right.ContainsKey('startMillis')) { $right['startMillis'] } else { '0' })",
        "endB=$(if ($right.ContainsKey('endMillis')) { $right['endMillis'] } else { '0' })",
        "timedOut=$($timedOut.ToString().ToLower())",
        "continuationA=$(if ($left.ContainsKey('continuation')) { $left['continuation'] } else { '' })",
        "continuationB=$(if ($right.ContainsKey('continuation')) { $right['continuation'] } else { '' })"
    )
    $factsPath = Join-Path $runDir "facts.txt"
    Set-Content -LiteralPath $factsPath -Encoding UTF8 -Value $facts
    $inspect = Start-LoadJava @(
        "-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar,
        "inspect-production", (Join-Path $runDir "manifest.txt"), $factsPath)
    $inspectOk = Wait-LoadExit $inspect 60
    $inspectOut = Get-QueueText $inspect.Stdout
    $inspectErr = Get-QueueText $inspect.Stderr
    Set-Content -LiteralPath (Join-Path $runDir "inspect.stdout.txt") -Encoding UTF8 -Value $inspectOut
    Set-Content -LiteralPath (Join-Path $runDir "inspect.stderr.txt") -Encoding UTF8 -Value $inspectErr
    $verdict = "TECHNICAL"
    $reason = "inspector did not return a verdict"
    $overlap = $false
    $docA = ""
    $docB = ""
    $available = ""
    $inTransit = ""
    $idle = -1
    $itemStatus = ""
    $releasedQty = ""
    $postedReleases = ""
    $postedCancellations = ""
    $requirementStatus = ""
    $coverage = ""
    $consumptionQty = ""
    if ($inspectOk -and $inspect.Process.ExitCode -eq 0) {
        foreach ($line in ($inspectOut -split "`n")) {
            if ($line -match "^VERDICT=(.*)$") { $verdict = $matches[1].Trim() }
            elseif ($line -match "^REASON=(.*)$") { $reason = $matches[1].Trim() }
            elseif ($line -match "^OVERLAP=(.*)$") { $overlap = $matches[1].Trim() -eq "true" }
            elseif ($line -match "^DOC_A=(.*)$") { $docA = $matches[1].Trim() }
            elseif ($line -match "^DOC_B=(.*)$") { $docB = $matches[1].Trim() }
            elseif ($line -match "^AVAILABLE=(.*)$") { $available = $matches[1].Trim() }
            elseif ($line -match "^IN_TRANSIT=(.*)$") { $inTransit = $matches[1].Trim() }
            elseif ($line -match "^IDLE_IN_TRANSACTION=(.*)$") { $idle = [int]$matches[1].Trim() }
            elseif ($line -match "^ITEM_STATUS=(.*)$") { $itemStatus = $matches[1].Trim() }
            elseif ($line -match "^RELEASED_QTY=(.*)$") { $releasedQty = $matches[1].Trim() }
            elseif ($line -match "^POSTED_RELEASES=(.*)$") { $postedReleases = $matches[1].Trim() }
            elseif ($line -match "^POSTED_CANCELLATIONS=(.*)$") { $postedCancellations = $matches[1].Trim() }
            elseif ($line -match "^REQUIREMENT_STATUS=(.*)$") { $requirementStatus = $matches[1].Trim() }
            elseif ($line -match "^COVERAGE=(.*)$") { $coverage = $matches[1].Trim() }
            elseif ($line -match "^CONSUMPTION_QTY=(.*)$") { $consumptionQty = $matches[1].Trim() }
        }
    }
    $deadlocksAfter = [int64](Invoke-PgScalar "SELECT deadlocks FROM pg_stat_database WHERE datname = current_database()")
    return [pscustomobject]@{
        Scenario = $scenario
        RunId = $runId
        Verdict = $verdict
        Reason = $reason
        Overlap = $overlap
        OutcomeA = $outcomeA
        OutcomeB = $outcomeB
        ClassA = $(if ($left.ContainsKey("code")) { $left["code"] } else { "" })
        ClassB = $(if ($right.ContainsKey("code")) { $right["code"] } else { "" })
        StartA = $(if ($left.ContainsKey("startMillis")) { $left["startMillis"] } else { "0" })
        EndA = $(if ($left.ContainsKey("endMillis")) { $left["endMillis"] } else { "0" })
        StartB = $(if ($right.ContainsKey("startMillis")) { $right["startMillis"] } else { "0" })
        EndB = $(if ($right.ContainsKey("endMillis")) { $right["endMillis"] } else { "0" })
        DocA = $docA
        DocB = $docB
        Available = $available
        InTransit = $inTransit
        PeakWsA = $peakWsA
        PeakWsB = $peakWsB
        PeakPrivateA = $peakPrivateA
        PeakPrivateB = $peakPrivateB
        CpuA = $cpuA
        CpuB = $cpuB
        CpuPercent = $cpuMax
        PgMax = $pgMax
        LockWaits = $lockMax
        DeadlockDelta = ($deadlocksAfter - $deadlocksBefore)
        Idle = $idle
        UserRefA = $(if ($manifest.ContainsKey("userRefA")) { $manifest["userRefA"] } else { "" })
        UserRefB = $(if ($manifest.ContainsKey("userRefB")) { $manifest["userRefB"] } else { "" })
        ItemStatus = $itemStatus
        ReleasedQty = $releasedQty
        PostedReleases = $postedReleases
        PostedCancellations = $postedCancellations
        RequirementStatus = $requirementStatus
        Coverage = $coverage
        ConsumptionQty = $consumptionQty
    }
}

$beforePilot = Get-DockerIdentity "tmp-stage5-pg"
$beforeLoad = Get-DockerIdentity "tmp-load-pg"
$maxConnectionsBefore = Invoke-PgScalar "SHOW max_connections"
$sharedBuffersBefore = Invoke-PgScalar "SHOW shared_buffers"
$pageBaseline = (Get-MemoryStatus).PageUsed
$memoryBefore = Get-MemoryStatus

$smoke = Start-LoadJava @("-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "smoke")
$smokeOk = Wait-LoadExit $smoke 240
$smokeOut = Get-QueueText $smoke.Stdout
$smokeErr = Get-QueueText $smoke.Stderr
Set-Content -LiteralPath (Join-Path $reportRoot "smoke-xmx512.stdout.txt") -Encoding UTF8 -Value $smokeOut
Set-Content -LiteralPath (Join-Path $reportRoot "smoke-xmx512.stderr.txt") -Encoding UTF8 -Value $smokeErr
$smokeExit = $(if ($smokeOk) { [int]$smoke.Process.ExitCode } else { -1 })
Write-Host "SMOKE_XMX512_EXIT=$smokeExit AVAILABLE_BYTES=$($memoryBefore.Available)"

$attempts = @()
$stop = $false
if (-not $smokeOk -or $smokeExit -ne 0) {
    $stop = $true
} elseif ($memoryBefore.Available -lt (2560L * 1MB)) {
    $stop = $true
}

if (-not $stop) {
    foreach ($scenario in @("A", "B", "C")) {
        $passes = 0
        for ($attempt = 1; $attempt -le 4; $attempt++) {
            if ($stop) { break }
            if ($attempt -gt 1 -and $passes -lt 1) { break }
            $runId = (Get-Date -Format "yyMMddHHmmss") + $scenario + $attempt
            Write-Host "ATTEMPT_START scenario=$scenario runId=$runId"
            $one = Invoke-Attempt $scenario $runId $pageBaseline
            Write-Host "ATTEMPT_DONE scenario=$scenario runId=$runId verdict=$($one.Verdict) overlap=$($one.Overlap) reason=$($one.Reason)"
            $attempts += $one
            if ($one.Verdict -eq "FAILED_INVARIANTS") {
                $stop = $true
                break
            }
            if ($one.Verdict -eq "PASS") {
                $passes++
            } else {
                break
            }
        }
    }
}

$afterPilot = Get-DockerIdentity "tmp-stage5-pg"
$afterLoad = Get-DockerIdentity "tmp-load-pg"
$maxConnectionsAfter = Invoke-PgScalar "SHOW max_connections"
$sharedBuffersAfter = Invoke-PgScalar "SHOW shared_buffers"
$memoryAfter = Get-MemoryStatus

$passA = @($attempts | Where-Object { $_.Scenario -eq "A" -and $_.Verdict -eq "PASS" }).Count
$passB = @($attempts | Where-Object { $_.Scenario -eq "B" -and $_.Verdict -eq "PASS" }).Count
$passC = @($attempts | Where-Object { $_.Scenario -eq "C" -and $_.Verdict -eq "PASS" }).Count
$failed = @($attempts | Where-Object { $_.Verdict -eq "FAILED_INVARIANTS" }).Count
$technical = @($attempts | Where-Object { $_.Verdict -eq "TECHNICAL" -or $_.Verdict -eq "BLOCKED" }).Count
$overall = "PARTIAL"
if (-not $smokeOk -or $smokeExit -ne 0 -or $memoryBefore.Available -lt (2560L * 1MB)) {
    $overall = "BLOCKED"
} elseif ($failed -gt 0) {
    $overall = "FAILED INVARIANTS"
} elseif ($passA -ge 1 -and $passB -ge 1 -and $passC -ge 1 -and $technical -eq 0) {
    $overall = "PASS"
} elseif ($attempts.Count -eq 0) {
    $overall = "BLOCKED"
}

$lines = New-Object System.Collections.Generic.List[string]
[void]$lines.Add("OVERALL=$overall")
[void]$lines.Add("SMOKE_XMX512_EXIT=$smokeExit")
[void]$lines.Add("AVAILABLE_BEFORE_BYTES=$($memoryBefore.Available)")
[void]$lines.Add("AVAILABLE_AFTER_BYTES=$($memoryAfter.Available)")
[void]$lines.Add("PAGE_USED_BEFORE_BYTES=$($memoryBefore.PageUsed)")
[void]$lines.Add("PAGE_USED_AFTER_BYTES=$($memoryAfter.PageUsed)")
[void]$lines.Add("PILOT_BEFORE=$beforePilot")
[void]$lines.Add("PILOT_AFTER=$afterPilot")
[void]$lines.Add("PILOT_UNCHANGED=$($beforePilot -eq $afterPilot)")
[void]$lines.Add("LOAD_PG_BEFORE=$beforeLoad")
[void]$lines.Add("LOAD_PG_AFTER=$afterLoad")
[void]$lines.Add("LOAD_PG_UNCHANGED=$($beforeLoad -eq $afterLoad)")
[void]$lines.Add("MAX_CONNECTIONS_BEFORE=$maxConnectionsBefore")
[void]$lines.Add("MAX_CONNECTIONS_AFTER=$maxConnectionsAfter")
[void]$lines.Add("SHARED_BUFFERS_BEFORE=$sharedBuffersBefore")
[void]$lines.Add("SHARED_BUFFERS_AFTER=$sharedBuffersAfter")
foreach ($row in $attempts) {
    [void]$lines.Add("ATTEMPT scenario=$($row.Scenario) run=$($row.RunId) verdict=$($row.Verdict) overlap=$($row.Overlap) outcomeA=$($row.OutcomeA) codeA=$($row.ClassA) outcomeB=$($row.OutcomeB) codeB=$($row.ClassB) item=$($row.ItemStatus) released=$($row.ReleasedQty) releases=$($row.PostedReleases) cancellations=$($row.PostedCancellations) requirement=$($row.RequirementStatus) coverage=$($row.Coverage) consumption=$($row.ConsumptionQty) available=$($row.Available) userA=$($row.UserRefA) userB=$($row.UserRefB) startA=$($row.StartA) endA=$($row.EndA) startB=$($row.StartB) endB=$($row.EndB) peakWsA=$($row.PeakWsA) peakWsB=$($row.PeakWsB) peakPrivateA=$($row.PeakPrivateA) peakPrivateB=$($row.PeakPrivateB) cpuA=$($row.CpuA) cpuB=$($row.CpuB) cpuPercent=$($row.CpuPercent) pgMax=$($row.PgMax) lockWaits=$($row.LockWaits) deadlockDelta=$($row.DeadlockDelta) idle=$($row.Idle) reason=$($row.Reason)")
}
$summaryPath = Join-Path $reportRoot "summary.txt"
Set-Content -LiteralPath $summaryPath -Encoding UTF8 -Value $lines
Write-Host "OVERALL=$overall"
Write-Host "SUMMARY=$summaryPath"
if ($overall -eq "FAILED INVARIANTS") { exit 2 }
if ($overall -eq "BLOCKED") { exit 4 }
if ($overall -eq "PARTIAL") { exit 3 }
exit 0
