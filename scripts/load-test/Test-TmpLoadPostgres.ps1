# Read-only checks for the isolated TMP load-test PostgreSQL environment.
# Does not create, delete, start, or stop containers. Does not print secrets.
#
# Usage (from repo root):
#   powershell -ExecutionPolicy Bypass -File .\scripts\load-test\Test-TmpLoadPostgres.ps1

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

. (Join-Path $PSScriptRoot "_LoadCommon.ps1")

$paths = Get-TmpLoadPaths
$failures = New-Object System.Collections.Generic.List[string]

function Add-Check {
    param(
        [Parameter(Mandatory = $true)][string] $Name,
        [Parameter(Mandatory = $true)][bool] $Ok,
        [Parameter(Mandatory = $true)][string] $Detail
    )
    if ($Ok) {
        Write-Host ("PASS  {0}  {1}" -f $Name, $Detail)
    } else {
        Write-Host ("FAIL  {0}  {1}" -f $Name, $Detail)
        $script:failures.Add("${Name}: ${Detail}")
    }
}

function Get-DockerText {
    param([Parameter(Mandatory = $true)][string] $Text)
    return ([string]$Text).Trim()
}

$id = Get-TmpLoadContainerId -ContainerName $paths.Container
Add-Check -Name "container-exists" -Ok ($null -ne $id) -Detail $(if ($id) { $paths.Container } else { "missing; this script does not create it" })
if (-not $id) {
    Write-Host ("FAILED {0} check(s)." -f $failures.Count)
    exit 1
}

$status = Get-DockerText (docker inspect $paths.Container --format '{{.State.Status}}')
$image = Get-DockerText (docker inspect $paths.Container --format '{{.Config.Image}}')
$restart = Get-DockerText (docker inspect $paths.Container --format '{{.HostConfig.RestartPolicy.Name}}')
$memory = [int64](Get-DockerText (docker inspect $paths.Container --format '{{.HostConfig.Memory}}'))
$nano = [int64](Get-DockerText (docker inspect $paths.Container --format '{{.HostConfig.NanoCpus}}'))
$portsJson = Get-DockerText (docker inspect $paths.Container --format '{{json .HostConfig.PortBindings}}')
$mountJson = Get-DockerText (docker inspect $paths.Container --format '{{json .Mounts}}')
if ($LASTEXITCODE -ne 0) {
    throw "docker inspect failed for $($paths.Container)."
}

Add-Check -Name "container-running" -Ok ($status -eq "running") -Detail $status
Add-Check -Name "image" -Ok ($image -eq $paths.Image) -Detail $image
Add-Check -Name "restart-policy" -Ok ($restart -eq "no") -Detail $restart
Add-Check -Name "memory-cap" -Ok ($memory -eq $paths.ExpectedMemoryBytes) -Detail "$memory bytes"
Add-Check -Name "cpu-cap" -Ok ($nano -eq $paths.ExpectedNanoCpus) -Detail "$nano ns"

$bindings = $portsJson | ConvertFrom-Json
$published = @($bindings.'5432/tcp')
$portOk = $false
$portDetail = $portsJson
if ($published.Count -eq 1) {
    $portOk = ([string]$published[0].HostIp -eq $paths.HostAddress -and [string]$published[0].HostPort -eq [string]$paths.HostPort)
    $portDetail = "{0}:{1}" -f $published[0].HostIp, $published[0].HostPort
}
Add-Check -Name "published-port" -Ok $portOk -Detail $portDetail

$volumeOk = ($mountJson.Contains('"Name":"tmp-load-pgdata"') -and $mountJson.Contains('"Destination":"/var/lib/postgresql/data"'))
Add-Check -Name "data-volume" -Ok $volumeOk -Detail $paths.Volume

$listeners = @(Get-NetTCPConnection -LocalPort $paths.HostPort -State Listen -ErrorAction SilentlyContinue)
$listenAddresses = @($listeners | ForEach-Object { $_.LocalAddress } | Sort-Object -Unique)
$listenOk = ($listenAddresses.Count -eq 1 -and $listenAddresses[0] -eq $paths.HostAddress)
Add-Check -Name "host-listen" -Ok $listenOk -Detail ($(if ($listenAddresses.Count -eq 0) { "no listener" } else { $listenAddresses -join "," }))

$pilotId = @(docker ps -aq --filter "name=^$($paths.PilotContainer)$")
if ($pilotId.Count -eq 1) {
    $pilotMountJson = Get-DockerText (docker inspect $paths.PilotContainer --format '{{json .Mounts}}')
    if ($LASTEXITCODE -ne 0) {
        Add-Check -Name "pilot-isolation" -Ok $false -Detail "could not inspect $($paths.PilotContainer)"
    } else {
        $sharesVolume = $pilotMountJson.Contains('"Name":"tmp-load-pgdata"')
        Add-Check -Name "pilot-isolation" -Ok (-not $sharesVolume) -Detail "load volume is not mounted by $($paths.PilotContainer)"
    }
} else {
    Add-Check -Name "pilot-isolation" -Ok $true -Detail "$($paths.PilotContainer) is not present; load volume is $($paths.Volume)"
}

if ($status -eq "running") {
    $roleSql = "SELECT rolsuper, rolcreatedb, rolcreaterole, rolreplication, rolbypassrls, rolcanlogin FROM pg_roles WHERE rolname = '$($paths.AppRole)';"
    $roleRow = Get-DockerText (docker exec $paths.Container psql -U postgres -d postgres -v ON_ERROR_STOP=1 -tA -c $roleSql)
    $roleExit = $LASTEXITCODE
    $roleOk = ($roleExit -eq 0 -and $roleRow -eq "f|f|f|f|f|t")
    Add-Check -Name "app-role" -Ok $roleOk -Detail $(if ($roleOk) { "LOGIN and no admin attributes" } else { "row='$roleRow' exit=$roleExit" })

    $dbSql = "SELECT pg_catalog.pg_get_userbyid(datdba) || '|' || pg_encoding_to_char(encoding) FROM pg_database WHERE datname = '$($paths.Database)';"
    $dbRow = Get-DockerText (docker exec $paths.Container psql -U postgres -d postgres -v ON_ERROR_STOP=1 -tA -c $dbSql)
    $dbExit = $LASTEXITCODE
    $dbOk = ($dbExit -eq 0 -and $dbRow -eq "$($paths.AppRole)|UTF8")
    Add-Check -Name "database" -Ok $dbOk -Detail $(if ($dbOk) { "$($paths.Database) owner=$($paths.AppRole) encoding=UTF8" } else { "row='$dbRow' exit=$dbExit" })

    $tableSql = "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname NOT IN ('pg_catalog','information_schema') AND c.relkind IN ('r','p');"
    $tableCount = Get-DockerText (docker exec $paths.Container psql -U postgres -d $paths.Database -v ON_ERROR_STOP=1 -tA -c $tableSql)
    $tableExit = $LASTEXITCODE
    Add-Check -Name "no-app-tables" -Ok ($tableExit -eq 0 -and $tableCount -eq "0") -Detail "relations=$tableCount"

    $version = Get-DockerText (docker exec $paths.Container psql -U postgres -d postgres -v ON_ERROR_STOP=1 -tA -c "SHOW server_version;")
    $maxConn = Get-DockerText (docker exec $paths.Container psql -U postgres -d postgres -v ON_ERROR_STOP=1 -tA -c "SHOW max_connections;")
    Add-Check -Name "postgres-version" -Ok ($LASTEXITCODE -eq 0 -and $version.StartsWith("16.")) -Detail $version
    Add-Check -Name "max-connections" -Ok ($maxConn -eq "100") -Detail $maxConn

    if (Test-Path -LiteralPath $paths.CredFile) {
        $map = Read-TmpLoadEnvFile -Path $paths.CredFile
        $url = [string]$map["TMP_LOAD_DB_URL"]
        $user = [string]$map["TMP_LOAD_DB_USERNAME"]
        $pass = [string]$map["TMP_LOAD_DB_PASSWORD"]
        $urlOk = ($url -eq "jdbc:postgresql://127.0.0.1:55433/tmp_load_test")
        foreach ($fragment in $paths.ForbiddenUrlFragments) {
            if ($url -like "*${fragment}*") { $urlOk = $false }
        }
        $passOk = ($user -eq $paths.AppRole -and $pass -match "^[0-9a-f]{64}$")
        Add-Check -Name "credentials-file" -Ok ($urlOk -and $passOk) -Detail "url and username match the load database; password not shown"
        if ($urlOk -and $passOk) {
            $containerIp = (docker inspect -f '{{range.NetworkSettings.Networks}}{{.IPAddress}}{{end}}' $paths.Container).Trim()
            $pgpassFile = Join-Path $paths.CredDir "client.pgpass"
            $utf8 = New-Object System.Text.UTF8Encoding $false
            [System.IO.File]::WriteAllText($pgpassFile, "${containerIp}:5432:$($paths.Database):$($paths.AppRole):${pass}`n", $utf8)
            $loginOk = $false
            try {
                docker cp $pgpassFile "$($paths.Container):/tmp/tmp-load.pgpass" | Out-Null
                if ($LASTEXITCODE -eq 0) {
                    docker exec $paths.Container chmod 600 /tmp/tmp-load.pgpass | Out-Null
                }
                $who = Get-DockerText (docker exec -e PGPASSFILE=/tmp/tmp-load.pgpass $paths.Container psql -w -h $containerIp -p 5432 -U $paths.AppRole -d $paths.Database -v ON_ERROR_STOP=1 -tA -c "SELECT current_user;")
                $loginOk = ($LASTEXITCODE -eq 0 -and $who -eq $paths.AppRole)
            } finally {
                if (Test-Path -LiteralPath $pgpassFile) {
                    Remove-Item -LiteralPath $pgpassFile -Force
                }
                docker exec $paths.Container rm -f /tmp/tmp-load.pgpass | Out-Null
            }
            Add-Check -Name "app-login" -Ok $loginOk -Detail "TCP password authentication as $($paths.AppRole)"
        }
    } else {
        Add-Check -Name "credentials-file" -Ok $false -Detail "missing $($paths.CredFile)"
    }
}

if ($failures.Count -gt 0) {
    Write-Host ("FAILED {0} check(s)." -f $failures.Count)
    exit 1
}
Write-Host "ALL CHECKS PASSED"
exit 0
