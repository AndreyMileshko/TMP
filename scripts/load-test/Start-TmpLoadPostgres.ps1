# Start the existing isolated load-test PostgreSQL container.
# Does not create the container, does not delete anything, and does not
# touch tmp-stage5-pg or any other container.
#
# Usage (from repo root):
#   powershell -ExecutionPolicy Bypass -File .\scripts\load-test\Start-TmpLoadPostgres.ps1

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

. (Join-Path $PSScriptRoot "_LoadCommon.ps1")

$paths = Get-TmpLoadPaths
$id = Get-TmpLoadContainerId -ContainerName $paths.Container
if (-not $id) {
    throw "Container $($paths.Container) does not exist. This script does not create it."
}

$inspect = docker inspect $paths.Container --format "{{.Name}}|{{.Config.Image}}|{{.State.Status}}|{{.HostConfig.RestartPolicy.Name}}|{{json .HostConfig.PortBindings}}"
if ($LASTEXITCODE -ne 0) {
    throw "docker inspect failed for $($paths.Container)."
}
$parts = $inspect.Split("|")
if ($parts.Count -ne 5) {
    throw "Unexpected inspect output for $($paths.Container)."
}
$name = $parts[0]
$image = $parts[1]
$status = $parts[2]
$restart = $parts[3]
$portsJson = $parts[4]

if ($name -ne "/$($paths.Container)") {
    throw "Refusing to start unexpected container name: $name"
}
if ($image -ne $paths.Image) {
    throw "Refusing to start $($paths.Container): image is $image, expected $($paths.Image)."
}
if ($restart -ne "no") {
    throw "Refusing to start $($paths.Container): restart policy is '$restart', expected 'no'."
}

$bindings = $portsJson | ConvertFrom-Json
$published = @($bindings.'5432/tcp')
if ($published.Count -ne 1) {
    throw "Refusing to start $($paths.Container): expected exactly one 5432/tcp binding."
}
$hostIp = [string]$published[0].HostIp
$hostPort = [string]$published[0].HostPort
if ($hostIp -ne $paths.HostAddress -or $hostPort -ne [string]$paths.HostPort) {
    throw "Refusing to start $($paths.Container): port is ${hostIp}:${hostPort}, expected $($paths.HostAddress):$($paths.HostPort)."
}

if ($status -eq "running") {
    Write-Host "Already running: $($paths.Container) on $($paths.HostAddress):$($paths.HostPort)"
    exit 0
}
if ($status -ne "exited" -and $status -ne "created") {
    throw "Refusing to start $($paths.Container) from status '$status'."
}

Write-Host "Starting $($paths.Container) (status was $status)."
docker start $paths.Container | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "docker start failed for $($paths.Container)."
}

$deadline = (Get-Date).AddSeconds(60)
$ready = $false
do {
    docker exec $paths.Container pg_isready -U postgres -q | Out-Null
    if ($LASTEXITCODE -eq 0) {
        $ready = $true
        break
    }
    Start-Sleep -Seconds 1
} while ((Get-Date) -lt $deadline)

if (-not $ready) {
    throw "$($paths.Container) did not become ready within 60 seconds."
}

Write-Host "Ready: $($paths.Container) listening on $($paths.HostAddress):$($paths.HostPort)"
exit 0
