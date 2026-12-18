# Ensure the existing tmp-stage5-pg container is running and PostgreSQL accepts connections.
# Does not create containers, volumes, or databases.

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Get-TmpPilotPostgresConstants {
    [pscustomobject]@{
        Container = "tmp-stage5-pg"
        HostPort  = "55432"
        DbName    = "tmp_pilot"
    }
}

function Assert-TmpDockerAvailable {
    $docker = Get-Command docker -ErrorAction SilentlyContinue
    if ($null -eq $docker) {
        throw @"
Docker CLI was not found in PATH.
Install Docker Desktop and ensure the tmp-stage5-pg container already exists.
This launcher does not create PostgreSQL containers.
"@
    }
    docker version --format "{{.Server.Version}}" 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw @"
Docker does not appear to be running.
Start Docker Desktop, then run this launcher again.
This launcher does not create PostgreSQL containers.
"@
    }
}

function Get-TmpPilotContainerId {
    param([Parameter(Mandatory = $true)][string] $ContainerName)
    $ids = @(docker ps -aq --filter "name=^$ContainerName$")
    if ($LASTEXITCODE -ne 0) {
        throw "docker ps failed while looking up $ContainerName."
    }
    if ($ids.Count -eq 0) {
        throw @"
PostgreSQL container '$ContainerName' was not found.
This launcher only starts an existing container; it does not create one.
"@
    }
    if ($ids.Count -gt 1) {
        throw "Multiple containers match name '$ContainerName'. Resolve manually."
    }
    return $ids[0]
}

function Test-TmpPilotPortBinding {
    param(
        [Parameter(Mandatory = $true)][string] $PortsJson,
        [Parameter(Mandatory = $true)][string] $ExpectedHostPort
    )
    $bindings = $PortsJson | ConvertFrom-Json
    $published = @($bindings.'5432/tcp')
    if ($published.Count -ne 1) {
        throw "Expected exactly one 5432/tcp host binding on tmp-stage5-pg."
    }
    $hostPort = [string]$published[0].HostPort
    if ($hostPort -ne $ExpectedHostPort) {
        throw "Container port is $hostPort, expected host port $ExpectedHostPort."
    }
    $hostIp = [string]$published[0].HostIp
    if ($hostIp -ne "" -and $hostIp -ne "0.0.0.0" -and $hostIp -ne "127.0.0.1") {
        Write-Host "Note: container publishes 5432 on host IP '$hostIp' port $hostPort."
    }
}

function Wait-TmpPilotPostgresReady {
    param(
        [Parameter(Mandatory = $true)][string] $Container,
        [int] $TimeoutSeconds = 60
    )
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        docker exec $Container pg_isready -U postgres -q 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) {
            return
        }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)
    throw "PostgreSQL in '$Container' did not become ready within $TimeoutSeconds seconds."
}

function Ensure-TmpPilotPostgres {
    [CmdletBinding()]
    param()

    $c = Get-TmpPilotPostgresConstants
    Assert-TmpDockerAvailable
    $null = Get-TmpPilotContainerId -ContainerName $c.Container

    $inspect = docker inspect $c.Container --format "{{.Name}}|{{.State.Status}}|{{json .HostConfig.PortBindings}}"
    if ($LASTEXITCODE -ne 0) {
        throw "docker inspect failed for $($c.Container)."
    }
    $parts = $inspect.Split("|")
    if ($parts.Count -ne 3) {
        throw "Unexpected docker inspect output."
    }
    $name = $parts[0]
    $status = $parts[1]
    $portsJson = $parts[2]
    if ($name -ne "/$($c.Container)") {
        throw "Unexpected container name: $name"
    }
    Test-TmpPilotPortBinding -PortsJson $portsJson -ExpectedHostPort $c.HostPort

    if ($status -eq "running") {
        Write-Host "PostgreSQL container '$($c.Container)' is already running (localhost:$($c.HostPort)/$($c.DbName))."
        Wait-TmpPilotPostgresReady -Container $c.Container -TimeoutSeconds 15
        return
    }
    if ($status -ne "exited" -and $status -ne "created") {
        throw "Refusing to start '$($c.Container)' from status '$status'."
    }

    Write-Host "Starting existing container '$($c.Container)' (was $status)."
    docker start $c.Container | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw "docker start failed for $($c.Container)."
    }
    Wait-TmpPilotPostgresReady -Container $c.Container
    Write-Host "PostgreSQL ready on localhost:$($c.HostPort) (database $($c.DbName))."
}

if ($MyInvocation.InvocationName -ne '.') {
    Ensure-TmpPilotPostgres
}