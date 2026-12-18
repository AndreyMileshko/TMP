# Read-only network / Docker checks for remote TMP client connectivity (main computer).
# Does not change firewall, pg_hba, or PostgreSQL configuration.

Set-StrictMode -Version Latest
$ErrorActionPreference = "Continue"

$container = "tmp-stage5-pg"
$port = 55432

Write-Host "TMP remote connectivity assessment (read-only)"
Write-Host ""

$dockerOk = $false
try {
    docker version --format "{{.Server.Version}}" 2>$null | Out-Null
    if ($LASTEXITCODE -eq 0) { $dockerOk = $true }
} catch { }

if (-not $dockerOk) {
    Write-Host "[!] Docker not available - skip container inspection."
} else {
    $id = @(docker ps -aq --filter "name=^$container$")
    if ($id.Count -eq 1) {
        $fmt = '{{.State.Status}}|{{json .HostConfig.PortBindings}}'
        $inspect = docker inspect $container --format $fmt
        Write-Host ('[OK] Container {0} found: {1}' -f $container, $inspect)
    } else {
        Write-Host "[!] Container $container not found."
    }
}

$localhostOk = Test-NetConnection -ComputerName localhost -Port $port -WarningAction SilentlyContinue |
    Select-Object -ExpandProperty TcpTestSucceeded
Write-Host "localhost:${port} TCP reachable: $localhostOk"

$ips = @(Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.IPAddress -notlike '127.*' -and $_.PrefixOrigin -ne 'WellKnown' } |
    Select-Object -ExpandProperty IPAddress -Unique)
Write-Host "Candidate LAN IPv4 addresses: $($ips -join ', ')"

foreach ($ip in $ips) {
    if ($ip -match '^(172\.|198\.18\.)') { continue }
    $ok = Test-NetConnection -ComputerName $ip -Port $port -WarningAction SilentlyContinue |
        Select-Object -ExpandProperty TcpTestSucceeded
    Write-Host "  ${ip}:${port} TCP (loopback via interface): $ok"
}

Write-Host ""
Write-Host "Manual verification still required:"
Write-Host "  - PostgreSQL pg_hba.conf allows client subnet for role tmp_pilot_app"
Write-Host "  - listen_addresses / Docker publish allows LAN (not only 127.0.0.1)"
Write-Host "  - Windows Firewall inbound rule for TCP $port (scope: LAN only)"
Write-Host "  - Authentication method and TLS policy per operations standard"
Write-Host "  - Real TMP sign-in from a second physical PC"