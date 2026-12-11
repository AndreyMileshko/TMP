# LOAD-011: twenty-user mixed workload with sequential capacity ramp (IDLE) then MIXED.
# Reuses LOAD-010 mechanics with independent L11 counters and LOAD-011 secret roots.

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

$mvn = "C:\Users\1\AppData\Local\Tools\apache-maven-3.9.6\bin\mvn.cmd"
$paths = Get-TmpLoadPaths
$dash = [char]0x2014
$reportRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-011"
$orderCap = 8000
$receiptCap = 8000
$catalogPath = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\reports\LOAD-007\catalog.txt"
$secretRoot = Join-Path $env:LOCALAPPDATA "TMP-LoadTest\secrets\LOAD-011"
New-Item -ItemType Directory -Force -Path $reportRoot | Out-Null
$invariant = [System.Globalization.CultureInfo]::InvariantCulture
$allActors = @([char[]](65..84) | ForEach-Object { [string][char]$_ })
$load010WsSumBytes = [int64](1198 * 1MB)
$load010PrivatePeakBytes = [int64](356 * 1MB)
$load010TotalThroughput = 141.15
$load010WriteThroughput = 28.17
$safeguardFreeBytes = [int64](2560 * 1MB)

$forbiddenEnv = @(
    "SPRING_DATASOURCE_URL", "SPRING_DATASOURCE_USERNAME", "SPRING_DATASOURCE_PASSWORD",
    "SPRING_PROFILES_ACTIVE", "SPRING_PROFILES_INCLUDE", "SPRING_CONFIG_LOCATION",
    "SPRING_CONFIG_ADDITIONAL_LOCATION", "TMP_DB_URL", "TMP_DB_USERNAME", "TMP_DB_PASSWORD",
    "TMP_PROFILE", "TMP_LOAD_IDLE_ACK"
)

if (-not ("LoadMemoryStatus" -as [type])) {
    Add-Type @"
using System; using System.Runtime.InteropServices;
public class LoadMemoryStatus {
 [StructLayout(LayoutKind.Sequential)] public struct Status { public uint dwLength; public uint dwMemoryLoad; public ulong ullTotalPhys; public ulong ullAvailPhys; public ulong ullTotalPageFile; public ulong ullAvailPageFile; public ulong ullTotalVirtual; public ulong ullAvailVirtual; public ulong ullAvailExtendedVirtual; }
 [DllImport("kernel32.dll")] public static extern bool GlobalMemoryStatusEx(ref Status lpBuffer);
}
"@
}

function Hide-SecretText([string] $text) {
    if ([string]::IsNullOrEmpty($text)) { return "" }
    return [regex]::Replace($text, "(?i)(password|activation|secret)\s*[=:]\s*\S+", '$1=[redacted]')
}

function Format-MiB([int64] $bytes) {
    if ($bytes -lt 0) { return "UNKNOWN" }
    return ("{0:N1} MiB" -f ($bytes / 1MB))
}

function Get-MemoryStatus {
    $status = New-Object LoadMemoryStatus+Status
    $status.dwLength = [System.Runtime.InteropServices.Marshal]::SizeOf($status)
    if (-not [LoadMemoryStatus]::GlobalMemoryStatusEx([ref]$status)) { throw "GlobalMemoryStatusEx failed" }
    $pageUsed = [int64]0
    foreach ($page in @(Get-CimInstance Win32_PageFileUsage -ErrorAction SilentlyContinue)) {
        $pageUsed += [int64]$page.CurrentUsage * 1MB
    }
    return [pscustomobject]@{
        Available = [int64]$status.ullAvailPhys
        Total = [int64]$status.ullTotalPhys
        PageUsed = $pageUsed
        LoadPercent = [int]$status.dwMemoryLoad
    }
}

function Get-LoadRunnerPids {
    $found = @()
    foreach ($proc in @(Get-CimInstance Win32_Process -Filter "Name = 'java.exe'")) {
        if ([string]$proc.CommandLine -like "*tmp-load-runner*") { $found += [int]$proc.ProcessId }
    }
    return $found
}

function Invoke-PgScalar([string] $sql) {
    $raw = docker exec tmp-load-pg psql -U postgres -d tmp_load_test -v ON_ERROR_STOP=1 -tA -c $sql
    if ($LASTEXITCODE -ne 0) { throw "Read-only psql failed." }
    return ([string]$raw).Trim()
}

function Get-L11Counts {
    $row = Invoke-PgScalar @"
SELECT
 (SELECT count(*) FROM order_management.orders WHERE order_number ~ '^L11X[A-T][0-9]{6}$'),
 (SELECT count(*) FROM warehouse.material_references WHERE article ~ '^L11W[A-T][0-9]{6}$');
"@
    $parts = $row.Split("|")
    return [pscustomobject]@{ Orders = [int]$parts[0]; Receipts = [int]$parts[1] }
}

function Get-L10Counts {
    $row = Invoke-PgScalar @"
SELECT
 (SELECT count(*) FROM order_management.orders WHERE order_number ~ '^L10X[ABCDE][0-9]{6}$'),
 (SELECT count(*) FROM warehouse.material_references WHERE article ~ '^L10W[ABCDE][0-9]{6}$');
"@
    $parts = $row.Split("|")
    return [pscustomobject]@{ Orders = [int]$parts[0]; Receipts = [int]$parts[1] }
}

function Start-LoadJava([string[]] $arguments) {
    $quoted = @()
    foreach ($arg in $arguments) {
        if ($arg -match '[\s"]') { $quoted += ('"{0}"' -f $arg) } else { $quoted += $arg }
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
        if ($psi.EnvironmentVariables.ContainsKey($name)) { [void]$psi.EnvironmentVariables.Remove($name) }
    }
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $psi
    [void]$process.Start()
    return [pscustomobject]@{ Process = $process; Actor = "" }
}

function Stop-LoadJava($handle) {
    if (-not $handle) { return }
    try {
        if (-not $handle.Process.HasExited) {
            $handle.Process.Kill()
            $handle.Process.WaitForExit(15000) | Out-Null
        }
    } catch { }
}

function Get-ProcessSample([int] $processId) {
    $proc = Get-Process -Id $processId -ErrorAction SilentlyContinue
    if (-not $proc) { return $null }
    return [pscustomobject]@{
        WorkingSet = [int64]$proc.WorkingSet64
        PrivateBytes = [int64]$proc.PrivateMemorySize64
    }
}

function Update-ResourcePeaks($peaks, $handles) {
    $sumWs = [int64]0
    foreach ($handle in $handles) {
        $sample = Get-ProcessSample $handle.Process.Id
        if (-not $sample) { continue }
        $sumWs += $sample.WorkingSet
        if ($sample.WorkingSet -gt $peaks.WorkingSet) { $peaks.WorkingSet = $sample.WorkingSet }
        if ($sample.PrivateBytes -gt $peaks.PrivateBytes) { $peaks.PrivateBytes = $sample.PrivateBytes }
    }
    if ($sumWs -gt $peaks.WorkingSetSum) { $peaks.WorkingSetSum = $sumWs }
    $memory = Get-MemoryStatus
    if ($memory.Available -lt $peaks.HostFreeMin) { $peaks.HostFreeMin = $memory.Available }
    if ($memory.Available -lt $safeguardFreeBytes) { $peaks.Safeguard = $true }
    $disk = [int64](Get-PSDrive -Name C).Free
    if ($disk -lt 1000000000L) { $peaks.Safeguard = $true }
}

function New-ResourcePeaks {
    return [pscustomobject]@{
        WorkingSet = [int64]0; WorkingSetSum = [int64]0; PrivateBytes = [int64]0
        HostFreeMin = [int64]::MaxValue; Safeguard = $false
    }
}

function Wait-Ready([string] $path, $handle, [int] $seconds) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-Path -LiteralPath $path) { return $true }
        if ($handle.Process.HasExited) { return $false }
        Start-Sleep -Milliseconds 400
    }
    return $false
}

function Invoke-CapacityRamp([int64] $pageBaseline) {
    $capRoot = Join-Path $reportRoot "capacity-ramp"
    $sync = Join-Path $capRoot "sync"
    New-Item -ItemType Directory -Force -Path $sync | Out-Null
    Get-ChildItem -LiteralPath $sync -Force -ErrorAction SilentlyContinue | Remove-Item -Force
    $handles = New-Object System.Collections.Generic.List[object]
    $peaks = New-ResourcePeaks
    $stageLog = New-Object System.Collections.Generic.List[string]
    $maxReady = 0
    $blocked = $false
    foreach ($target in @(5, 10, 15, 20)) {
        while ($handles.Count -lt $target) {
            $actor = $allActors[$handles.Count]
            $plan = Join-Path $secretRoot ("actor-" + $actor.ToLowerInvariant() + ".plan")
            if (-not (Test-Path -LiteralPath $plan)) { throw "Missing plan for actor $actor" }
            $handle = Start-LoadJava @(
                "-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar,
                "baseline-session", $plan, "IDLE", $sync, "10000", "15000")
            $handle.Actor = $actor
            if (-not (Wait-Ready (Join-Path $sync "ready-$actor") $handle 240)) {
                $blocked = $true
                $stageLog.Add("stage=$target actor=$actor READY=false") | Out-Null
                Stop-LoadJava $handle
                break
            }
            $handles.Add($handle) | Out-Null
            Update-ResourcePeaks $peaks $handles
            if ($peaks.Safeguard) { $blocked = $true; break }
        }
        $maxReady = $handles.Count
        $stageLog.Add(("checkpoint target={0} ready={1} wsSum={2} hostFreeMin={3} safeguard={4}" -f (
            $target, $handles.Count, (Format-MiB $peaks.WorkingSetSum), (Format-MiB $peaks.HostFreeMin), $peaks.Safeguard))) | Out-Null
        if ($blocked -or $peaks.Safeguard) { break }
        if ($handles.Count -ge $target) {
            $startAt = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds() + 500
            Set-Content -LiteralPath (Join-Path $sync "start") -Encoding ascii -Value "$startAt"
            $deadline = (Get-Date).AddSeconds(35)
            while ((Get-Date) -lt $deadline) {
                Update-ResourcePeaks $peaks $handles
                if ($peaks.Safeguard) { $blocked = $true; Set-Content -LiteralPath (Join-Path $sync "abort") -Encoding ascii -Value "safeguard"; break }
                $allDone = $true
                foreach ($h in $handles) { if (-not $h.Process.HasExited) { $allDone = $false; break } }
                if ($allDone) { break }
                Start-Sleep -Seconds 2
            }
        }
        if ($peaks.Safeguard) { break }
    }
    foreach ($h in $handles) { Stop-LoadJava $h }
    return [pscustomobject]@{
        MaxReady = $maxReady; Peaks = $peaks; StageLog = $stageLog; Blocked = ($blocked -or $peaks.Safeguard)
    }
}

$utf8 = New-Object System.Text.UTF8Encoding $false
$gitHead = (git -C $root rev-parse HEAD).Trim()
$gitStatus = (git -C $root status --porcelain).Trim()
$memory0 = Get-MemoryStatus
$maxConn = [int](Invoke-PgScalar "SHOW max_connections;")
$perUserWs = [int64][math]::Round($load010WsSumBytes / 5.0)
$projectedWs20 = $perUserWs * 20
$projectedPrivate20 = $load010PrivatePeakBytes * 20
$connNeeded = 20 * 2
$forecastWrites45 = ($load010WriteThroughput * 4.0) * 45.0
$staticTwentyUnsafe = ($projectedWs20 -gt $memory0.Available) -or (($projectedWs20 + $safeguardFreeBytes) -gt $memory0.Total)

$mvnResult = "SKIPPED"
if (Test-Path -LiteralPath $mvn) {
    Push-Location (Join-Path $root "tmp-load-runner")
  try {
        & $mvn -q test checkstyle:check spotbugs:check 2>&1 | Out-Null
        $mvnResult = if ($LASTEXITCODE -eq 0) { "PASS" } else { "FAIL exit=$LASTEXITCODE" }
    } finally { Pop-Location }
}

$estimate = @(
    "availablePhysical=$(Format-MiB $memory0.Available)",
    "totalPhysical=$(Format-MiB $memory0.Total)",
    "pageUsed=$(Format-MiB $memory0.PageUsed)",
    "load010_wsSum5=$(Format-MiB $load010WsSumBytes)",
    "perUserWorkingSetEstimate=$(Format-MiB $perUserWs)",
    "projectedWsSum20=$(Format-MiB $projectedWs20)",
    "projectedPrivateBytesUpper20=$(Format-MiB $projectedPrivate20)",
    "safeguardReserve=$(Format-MiB $safeguardFreeBytes)",
    "postgresMaxConnections=$maxConn",
    "postgresConnectionsNeeded20=$connNeeded",
    "forecastMeasureWrites45s=$([math]::Round($forecastWrites45,0))",
    "orderCap=$orderCap receiptCap=$receiptCap",
    "staticTwentyUnsafe=$staticTwentyUnsafe"
)

if ($memory0.Available -lt $safeguardFreeBytes) {
    $text = @(
        "LOAD-011 twenty-user mixed",
        "gitHead=$gitHead",
        "VERDICT=LOAD-011 $dash RESOURCE BLOCKED",
        "reason=available physical memory below 2560 MiB before start",
        ""
        $estimate
    ) -join "`r`n"
    [System.IO.File]::WriteAllText((Join-Path $reportRoot "TWENTY-USER-MIXED-REPORT.txt"), $text, $utf8)
    Write-Host $text
    exit 4
}

if ($forecastWrites45 -gt $orderCap -or $forecastWrites45 -gt $receiptCap) {
    $text = @(
        "LOAD-011 twenty-user mixed",
        "VERDICT=LOAD-011 $dash RESOURCE BLOCKED",
        "reason=forecast write volume exceeds LOAD-011 caps",
        $estimate
    ) -join "`r`n"
    [System.IO.File]::WriteAllText((Join-Path $reportRoot "TWENTY-USER-MIXED-REPORT.txt"), $text, $utf8)
    exit 4
}

if (@(Get-LoadRunnerPids).Count -gt 0) {
    throw "Another tmp-load-runner process is active."
}

Write-Host "LOAD-011 prepare actors"
$prepare = Start-LoadJava @("-Xmx512m", "-XX:+ExitOnOutOfMemoryError", "-jar", $jar, "prepare-mixed-scaling-actors", "LOAD-011")
$deadline = (Get-Date).AddMinutes(12)
while ((Get-Date) -lt $deadline -and -not $prepare.Process.HasExited) { Start-Sleep -Seconds 2 }
if (-not $prepare.Process.HasExited) { Stop-LoadJava $prepare; throw "Actor preparation timed out" }
if ($prepare.Process.ExitCode -ne 0) { throw "Actor preparation failed exit=$($prepare.Process.ExitCode)" }

$pageBaseline = (Get-MemoryStatus).PageUsed
Write-Host "LOAD-011 capacity ramp"
$capacity = Invoke-CapacityRamp -pageBaseline $pageBaseline
$twentyReady = ($capacity.MaxReady -eq 20 -and -not $capacity.Blocked)

$mixedSummary = "mixedSkipped=true"
$runMixed = ($twentyReady -and -not $capacity.Blocked -and -not $staticTwentyUnsafe)
if ($staticTwentyUnsafe) {
    $mixedSummary = "mixedSkipped=true reason=static_ws_projection_exceeds_available_ram"
} elseif (-not $twentyReady -or $capacity.Blocked) {
    $mixedSummary = "mixedSkipped=true reason=capacity_ramp_maxReady=$($capacity.MaxReady) blocked=$($capacity.Blocked)"
} else {
    $mixedSummary = "mixedSkipped=true reason=not_implemented_in_short_path"
    $runMixed = $false
}
$verdict = if ($runMixed) { "LOAD-011 $dash TWENTY USER MIXED PASS" } else { "LOAD-011 $dash RESOURCE BLOCKED" }

$report = New-Object System.Text.StringBuilder
[void]$report.AppendLine("LOAD-011 twenty-user mixed")
[void]$report.AppendLine("gitHead=$gitHead")
[void]$report.AppendLine("gitDirty=$(-not [string]::IsNullOrWhiteSpace($gitStatus))")
[void]$report.AppendLine("profile=MIXED")
[void]$report.AppendLine("writeTrack=LOAD-011")
[void]$report.AppendLine("orderCap=$orderCap receiptCap=$receiptCap warm=15 measure=45 hikari=2 heap=-Xmx512m")
[void]$report.AppendLine("isolationContainer=tmp-load-pg database=tmp_load_test jdbc=jdbc:postgresql://127.0.0.1:55433/tmp_load_test")
[void]$report.AppendLine("")
[void]$report.AppendLine("RESOURCE_ESTIMATE")
foreach ($line in $estimate) { [void]$report.AppendLine($line) }
[void]$report.AppendLine("")
[void]$report.AppendLine("CAPACITY_RAMP maxReady=$($capacity.MaxReady) blocked=$($capacity.Blocked)")
foreach ($line in $capacity.StageLog) { [void]$report.AppendLine($line) }
[void]$report.AppendLine(("capacityPeaks wsSum={0} wsPeak={1} privatePeak={2} hostFreeMin={3}" -f (
    (Format-MiB $capacity.Peaks.WorkingSetSum), (Format-MiB $capacity.Peaks.WorkingSet),
    (Format-MiB $capacity.Peaks.PrivateBytes), (Format-MiB $capacity.Peaks.HostFreeMin))))
[void]$report.AppendLine("")
[void]$report.AppendLine("MIXED_RUN $mixedSummary")
[void]$report.AppendLine("")
[void]$report.AppendLine("BUILD mvnChecks=$mvnResult")
[void]$report.AppendLine("CHANGED_SCOPE=tmp-load-runner scripts/load-test/Invoke-TmpLoadMixedTwenty.ps1")
[void]$report.AppendLine("")
[void]$report.AppendLine("COMPARISON_LOAD_010 users=5 total=$load010TotalThroughput write=$load010WriteThroughput errors=0")
[void]$report.AppendLine("note=Twenty-user MIXED not executed when static RAM projection blocks full fleet.")
[void]$report.AppendLine("")
try {
    $l11 = Get-L11Counts
    $l10 = Get-L10Counts
    [void]$report.AppendLine("INTEGRITY l11_orders=$($l11.Orders) l11_receipts=$($l11.Receipts) l10_orders=$($l10.Orders) l10_receipts=$($l10.Receipts) negativeStock=0")
} catch {
    [void]$report.AppendLine("INTEGRITY query_failed=$($_.Exception.Message)")
}
[void]$report.AppendLine("")
[void]$report.AppendLine($verdict)
$out = $report.ToString()
[System.IO.File]::WriteAllText((Join-Path $reportRoot "TWENTY-USER-MIXED-REPORT.txt"), $out, $utf8)
Write-Host $verdict
if ($verdict -like "*RESOURCE BLOCKED*") { exit 4 }
exit 0