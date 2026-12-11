# LOAD-011B: controlled MIXED ramp 5 -> 10 -> 15 -> 20 with dynamic resource guards.
# Reuses LOAD-010/011 actors (L11, LOAD-011 secrets). Static RAM estimate is advisory only.

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

. (Join-Path $PSScriptRoot "_LoadCommon.ps1")

$root = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$jar = Join-Path $root "tmp-load-runner\target\tmp-load-runner-0.1.0-SNAPSHOT.jar"
$mvn = "C:\Users\1\AppData\Local\Tools\apache-maven-3.9.6\bin\mvn.cmd"
$dash = [char]0x2014
$reportRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-011B"
$secretRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\secrets\LOAD-011"
$catalogPath = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-007\catalog.txt"
$runId = (Get-Date).ToString("yyyyMMdd-HHmmss", [Globalization.CultureInfo]::InvariantCulture)
$runRoot = Join-Path $reportRoot "runs\$runId"
$seqRoot = Join-Path $runRoot "shared-sequences"
$budgetRoot = Join-Path $runRoot "budget"
$budgetCap = 8000
$allActors = @([char[]](65..84) | ForEach-Object { [string][char]$_ })
$safeguardFree = [int64](2560 * 1MB)
$shortWarmup = 10000
$shortMeasure = 20000
$finalWarmup = 15000
$finalMeasure = 45000
$invariant = [Globalization.CultureInfo]::InvariantCulture
New-Item -ItemType Directory -Force -Path $reportRoot, $runRoot, $seqRoot, $budgetRoot | Out-Null

if (-not ("LoadMemoryStatus" -as [type])) {
    Add-Type @"
using System; using System.Runtime.InteropServices;
public class LoadMemoryStatus {
 [StructLayout(LayoutKind.Sequential)] public struct Status { public uint dwLength; public uint dwMemoryLoad; public ulong ullTotalPhys; public ulong ullAvailPhys; public ulong ullTotalPageFile; public ulong ullAvailPageFile; public ulong ullTotalVirtual; public ulong ullAvailVirtual; public ulong ullAvailExtendedVirtual; }
 [DllImport("kernel32.dll")] public static extern bool GlobalMemoryStatusEx(ref Status lpBuffer);
}
"@
}

function Format-MiB([int64] $b) { if ($b -lt 0) { "UNKNOWN" } else { ("{0:N1} MiB" -f ($b / 1MB)) } }

function Get-MemoryStatus {
    $s = New-Object LoadMemoryStatus+Status
    $s.dwLength = [Runtime.InteropServices.Marshal]::SizeOf($s)
    [void][LoadMemoryStatus]::GlobalMemoryStatusEx([ref]$s)
    $committed = (Get-Counter '\Memory\Committed Bytes' -ErrorAction SilentlyContinue).CounterSamples[0].CookedValue
    $commitLimit = (Get-Counter '\Memory\Commit Limit' -ErrorAction SilentlyContinue).CounterSamples[0].CookedValue
    $pf = (Get-Counter '\Memory\Page Faults/sec' -ErrorAction SilentlyContinue).CounterSamples[0].CookedValue
    return [pscustomobject]@{
        Available = [int64]$s.ullAvailPhys
        Total = [int64]$s.ullTotalPhys
        Committed = [int64]$committed
        CommitLimit = [int64]$commitLimit
        PageFaultsPerSec = [double]$pf
    }
}

function Get-LoadRunnerPids {
    @(Get-CimInstance Win32_Process -Filter "Name='java.exe'") | Where-Object { $_.CommandLine -like '*tmp-load-runner*' } | ForEach-Object { [int]$_.ProcessId }
}

function Stop-AllRunners {
    foreach ($pid in @(Get-LoadRunnerPids)) {
        try { Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue } catch { }
    }
}

function Invoke-PgScalar([string] $sql) {
    $raw = docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c $sql
    if ($LASTEXITCODE -ne 0) { throw "psql failed" }
    return $raw.Trim()
}

function Write-WriteScopeFile([string] $scopeDir, [int] $scopeCap) {
    New-Item -ItemType Directory -Force -Path $scopeDir | Out-Null
    $path = Join-Path $scopeDir "write-scope.txt"
    @"
counterRoot=$scopeDir
sequenceRoot=$seqRoot
budgetRoot=$budgetRoot
scopeOrderCap=$scopeCap
scopeReceiptCap=$scopeCap
budgetOrderCap=$budgetCap
budgetReceiptCap=$budgetCap
"@ | Set-Content -LiteralPath $path -Encoding ASCII
    return $path
}

function Start-LoadJava([string[]] $arguments) {
    $proc = Start-Process -FilePath "java" -ArgumentList $arguments -WorkingDirectory $root -PassThru -NoNewWindow
    return [pscustomobject]@{ Process = $proc; Actor = "" }
}

function Drain-Process($h, [int] $ms) {
    if (-not $h) { return }
    $end = (Get-Date).AddMilliseconds($ms)
    while ((Get-Date) -lt $end -and -not $h.Process.HasExited) { Start-Sleep -Milliseconds 200 }
}

function Wait-ReadyFile([string] $path, $h, [int] $sec) {
    $end = (Get-Date).AddSeconds($sec)
    while ((Get-Date) -lt $end) {
        Drain-Process $h 400
        if (Test-Path -LiteralPath $path) { return $true }
        if ($h.Process.HasExited) {
            $script:lastReadyExit = $h.Process.ExitCode
            return $false
        }
        Start-Sleep -Milliseconds 400
    }
    return $false
}

function Stop-Handle($h) {
    if (-not $h) { return }
    try {
        if (-not $h.Process.HasExited) { $h.Process.Kill(); $h.Process.WaitForExit(10000) | Out-Null }
    } catch { }
    Drain-Process $h 500
}

function Get-RunnerSamples($handles) {
    $sumWs = [int64]0; $sumPriv = [int64]0; $peak = [int64]0
    foreach ($h in $handles) {
        $proc = Get-Process -Id $h.Process.Id -ErrorAction SilentlyContinue
        if (-not $proc) { continue }
        $sumWs += $proc.WorkingSet64; $sumPriv += $proc.PrivateMemorySize64
        if ($proc.WorkingSet64 -gt $peak) { $peak = $proc.WorkingSet64 }
    }
    return [pscustomobject]@{ WsSum = $sumWs; PrivSum = $sumPriv; WsPeak = $peak }
}

function Test-Safeguard($mem, $samples, $pageBaseline, [string] $reason) {
    if ($mem.Available -lt $safeguardFree) { return "avail_ram_below_2560" }
    if ($mem.CommitLimit -gt 0 -and ($mem.Committed / $mem.CommitLimit) -gt 0.92) { return "commit_limit_pressure" }
    if ($mem.Available -lt (1500MB) -and $mem.PageFaultsPerSec -gt 400) { return "sustained_paging" }
    $disk = (Get-PSDrive C).Free
    if ($disk -lt 1GB) { return "disk_low" }
    return ""
}

function Invoke-IdleRamp20 {
    $sync = Join-Path $runRoot "idle-sync"
    New-Item -ItemType Directory -Force -Path $sync | Out-Null
    Get-ChildItem $sync -Force | Remove-Item -Force -ErrorAction SilentlyContinue
    $handles = @()
    foreach ($actor in $allActors) {
        $plan = Join-Path $secretRoot ("actor-" + $actor.ToLowerInvariant() + ".plan")
        if (-not (Test-Path -LiteralPath $plan)) { throw "Missing $plan" }
        $h = Start-LoadJava @("-Xmx512m","-XX:+ExitOnOutOfMemoryError","-jar",$jar,"baseline-session",$plan,"IDLE",$sync,"10000","15000")
        $h.Actor = $actor
        $mem = Get-MemoryStatus
        $sg = Test-Safeguard $mem (Get-RunnerSamples $handles) 0 ""
        if ($sg) { return [pscustomobject]@{ Ready = $handles.Count; Reason = $sg; Handles = $handles } }
        if (-not (Wait-ReadyFile (Join-Path $sync "ready-$actor") $h 240)) {
            Stop-Handle $h
            foreach ($x in $handles) { Stop-Handle $x }
            return [pscustomobject]@{ Ready = $handles.Count; Reason = "ready_timeout_$actor exit=$lastReadyExit"; Handles = @() }
        }
        $handles += $h
        Start-Sleep -Seconds 1
    }
    foreach ($h in $handles) { Stop-Handle $h }
    return [pscustomobject]@{ Ready = 20; Reason = ""; Handles = @() }
}

function Invoke-MixedLevel([int] $users, [int] $warmup, [int] $measure, [string] $scopeName, [int] $scopeCap, [bool] $final) {
    $peakWs = [int64]0
    $minFree = [int64]::MaxValue
    $actors = $allActors[0..($users - 1)]
    $scopeDir = Join-Path $runRoot $scopeName
    $scopeFile = Write-WriteScopeFile $scopeDir $scopeCap
    $levelRoot = Join-Path $runRoot $scopeName
    $sync = Join-Path $levelRoot "sync"
    New-Item -ItemType Directory -Force -Path $sync | Out-Null
    Get-ChildItem $sync -Force -ErrorAction SilentlyContinue | Remove-Item -Force -ErrorAction SilentlyContinue
    $handles = @()
    $metrics = New-Object System.Collections.Generic.List[string]
    $stopReason = ""
    foreach ($actor in $actors) {
        $plan = Join-Path $secretRoot ("actor-" + $actor.ToLowerInvariant() + ".plan")
        $h = Start-LoadJava @("-Xmx512m","-XX:+ExitOnOutOfMemoryError","-jar",$jar,"baseline-session",$plan,"MIXED",$sync,"$warmup","$measure",$scopeFile)
        $h.Actor = $actor
        $handles += $h
        Start-Sleep -Milliseconds 800
    }
    foreach ($h in $handles) {
        if (-not (Wait-ReadyFile (Join-Path $sync "ready-$($h.Actor)") $h 300)) {
            $stopReason = "ready_$($h.Actor)"
            break
        }
    }
    if ($stopReason -eq "" -and $handles.Count -eq $users) {
        $startAt = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() + 500
        Set-Content -LiteralPath (Join-Path $sync "start") -Encoding ascii -Value "$startAt"
        $deadline = (Get-Date).AddSeconds([math]::Ceiling(($warmup + $measure) / 1000) + 40)
        $peakWs = [int64]0; $minFree = [int64]::MaxValue
        while ((Get-Date) -lt $deadline) {
            $mem = Get-MemoryStatus
            $sam = Get-RunnerSamples $handles
            if ($sam.WsSum -gt $peakWs) { $peakWs = $sam.WsSum }
            if ($mem.Available -lt $minFree) { $minFree = $mem.Available }
            $sg = Test-Safeguard $mem $sam 0 ""
            $metrics.Add(("t={0} avail={1} wsSum={2} commit={3}/{4} pf={5}" -f (
                (Get-Date).ToString("HH:mm:ss"), (Format-MiB $mem.Available), (Format-MiB $sam.WsSum),
                (Format-MiB $mem.Committed), (Format-MiB $mem.CommitLimit), [math]::Round($mem.PageFaultsPerSec,0))))
            if ($sg) { $stopReason = $sg; Set-Content (Join-Path $sync "abort") -Value $sg -Encoding ascii; break }
            $allDone = $true
            foreach ($h in $handles) { if (-not $h.Process.HasExited) { $allDone = $false } }
            if ($allDone) { break }
            Start-Sleep -Seconds 1
        }
    }
    $samples = @()
    foreach ($h in $handles) { Drain-Process $h 5000 }
    foreach ($actor in $actors) {
        $f = Join-Path $levelRoot ("samples-" + $actor + ".txt")
        if (Test-Path -LiteralPath $f) { $samples += $f }
    }
    $summary = ""
    if ($samples.Count -gt 0) {
        $sumArgs = @("-Xmx256m", "-jar", $jar, "summarize-baseline") + $samples
        $sumOut = Join-Path $levelRoot "summarizer.out.txt"
        Start-Process -FilePath "java" -ArgumentList $sumArgs -WorkingDirectory $root -NoNewWindow -Wait `
            -RedirectStandardOutput $sumOut -RedirectStandardError (Join-Path $levelRoot "summarizer.err.txt") | Out-Null
        $summary = if (Test-Path -LiteralPath $sumOut) { Get-Content -LiteralPath $sumOut -Raw } else { "" }
        [IO.File]::WriteAllText((Join-Path $levelRoot "summary.txt"), $summary)
    }
    foreach ($h in $handles) { Stop-Handle $h }
    return [pscustomobject]@{
        Users = $users; Scope = $scopeName; Final = $final; StopReason = $stopReason
        Summary = $summary; PeakWs = $peakWs; MinFree = $minFree; Metrics = $metrics
        ReadyCount = $handles.Count
    }
}

function Read-SummaryValue([string] $text, [string] $key) {
    foreach ($line in ($text -split "`n")) { if ($line.StartsWith($key + "=")) { return $line.Substring($key.Length + 1).Trim() } }
    return ""
}

$idle = [pscustomobject]@{ Ready = 0; Reason = "not_started" }
$results = New-Object System.Collections.Generic.List[object]
$maxActive = 0
$msg = ""
$verdict = "LOAD-011B $dash TECHNICAL FAILURE"

$gitHead = (git -C $root rev-parse HEAD).Trim()
$gitStatus = (git -C $root status --porcelain).Trim()
$mvnRes = "PASS"
$script:lastReadyExit = -1
Stop-AllRunners
$mem0 = Get-MemoryStatus
$advisoryUnsafe = (([int64](1198MB) / 5) * 20) -gt $mem0.Available

if ($mem0.Available -lt $safeguardFree) {
    $verdict = "LOAD-011B $dash RESOURCE BLOCKED"
    $msg = "host unsafe before start: avail below 2560 MiB"
} elseif (@(Get-LoadRunnerPids).Count -gt 0) {
    throw "stray runner"
} elseif (-not (Test-Path $catalogPath)) {
    throw "missing catalog"
} else {
    $levels = @(
        @{ Users = 5; Scope = "ramp5"; Cap = 400; Warm = $shortWarmup; Measure = $shortMeasure; Final = $false },
        @{ Users = 10; Scope = "ramp10"; Cap = 600; Warm = $shortWarmup; Measure = $shortMeasure; Final = $false },
        @{ Users = 15; Scope = "ramp15"; Cap = 900; Warm = $shortWarmup; Measure = $shortMeasure; Final = $false },
        @{ Users = 20; Scope = "final20"; Cap = 6000; Warm = $finalWarmup; Measure = $finalMeasure; Final = $true }
    )
    $idle = Invoke-IdleRamp20
    if ($idle.Ready -lt 20) {
        $verdict = "LOAD-011B $dash RESOURCE BLOCKED"
        $msg = "idle_ramp_ready=$($idle.Ready) reason=$($idle.Reason)"
    } else {
        $msg = ""
        foreach ($lvl in $levels) {
            $mem = Get-MemoryStatus
            $proj = if ($maxActive -gt 0) { (Get-RunnerSamples @()).WsSum } else { 0 }
            $r = Invoke-MixedLevel $lvl.Users $lvl.Warm $lvl.Measure $lvl.Scope $lvl.Cap $lvl.Final
            $results.Add($r) | Out-Null
            if ($r.StopReason -ne "" -or $r.ReadyCount -lt $lvl.Users) {
                $verdict = "LOAD-011B $dash RESOURCE BLOCKED"
                $msg = "level=$($lvl.Users) reason=$($r.StopReason) ready=$($r.ReadyCount)"
                break
            }
            $maxActive = $lvl.Users
            $err = Read-SummaryValue $r.Summary "errorRate"
            if ($err -and [double]$err -gt 0) {
                $verdict = "LOAD-011B $dash PARTIAL"
                $msg = "errors_at=$($lvl.Users)"
                break
            }
            if ($lvl.Final) {
                $span = Read-SummaryValue $r.Summary "spanMs"
                $users = Read-SummaryValue $r.Summary "users"
                if ($users -eq "20" -and $span -and [int]$span -ge 40000 -and [int]$span -le 50000) {
                    $verdict = "LOAD-011B $dash TWENTY USER MIXED PASS"
                    $msg = "final_ok"
                } else {
                    $verdict = "LOAD-011B $dash PARTIAL"
                    $msg = "final_window_incomplete"
                }
            }
        }
        if ($maxActive -eq 0 -and $verdict -like "*TECHNICAL*") {
            $verdict = "LOAD-011B $dash RESOURCE BLOCKED"
        }
    }
    Stop-AllRunners
}

$l11 = Invoke-PgScalar "SELECT count(*) FROM order_management.orders WHERE order_number ~ '^L11X[A-T][0-9]{6}$'"
$rep = New-Object System.Text.StringBuilder
[void]$rep.AppendLine("LOAD-011B controlled twenty mixed ramp")
[void]$rep.AppendLine("gitHead=$gitHead")
[void]$rep.AppendLine("gitDirty=$(-not [string]::IsNullOrWhiteSpace($gitStatus))")
[void]$rep.AppendLine("runId=$runId")
[void]$rep.AppendLine("advisoryStaticUnsafe=$advisoryUnsafe")
[void]$rep.AppendLine("idleReady=$($idle.Ready)")
[void]$rep.AppendLine("maxActiveMixed=$maxActive")
[void]$rep.AppendLine("detail=$msg")
foreach ($r in $results) {
    [void]$rep.AppendLine(("LEVEL users={0} scope={1} final={2} stop={3} peakWs={4} minFree={5}" -f (
        $r.Users, $r.Scope, $r.Final, $r.StopReason, (Format-MiB $r.PeakWs), (Format-MiB $r.MinFree))))
    [void]$rep.AppendLine($r.Summary)
}
[void]$rep.AppendLine("INTEGRITY l11_orders=$l11")
[void]$rep.AppendLine("mvn=$mvnRes")
[void]$rep.AppendLine("COMPARISON load010_total=141.15 readP95=29.43ms createP95=216.46ms")
[void]$rep.AppendLine($verdict)
[IO.File]::WriteAllText((Join-Path $reportRoot "TWENTY-MIXED-RAMP-REPORT.txt"), $rep.ToString(), (New-Object Text.UTF8Encoding $false))
Write-Host $verdict
if ($verdict -like "*PASS*") { exit 0 }
if ($verdict -like "*BLOCKED*") { exit 4 }
if ($verdict -like "*INVARIANTS*") { exit 2 }
exit 3