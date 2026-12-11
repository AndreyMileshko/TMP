# Shared constants for the isolated TMP load-test PostgreSQL environment.
# Dot-source only. Does not start, stop, or delete containers.

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Get-TmpLoadPaths {
    $credDir = Join-Path $env:LOCALAPPDATA "TMP-LoadTest"
    [pscustomobject]@{
        CredDir              = $credDir
        CredFile             = Join-Path $credDir "credentials.env"
        Container            = "tmp-load-pg"
        Volume               = "tmp-load-pgdata"
        Image                = "postgres:16-alpine"
        Database             = "tmp_load_test"
        AppRole              = "tmp_load_app"
        HostAddress          = "127.0.0.1"
        HostPort             = 55433
        ExpectedMemoryBytes  = 1073741824
        ExpectedNanoCpus     = 2000000000
        # Read-only isolation check. This script must never start or stop it.
        PilotContainer       = "tmp-stage5-pg"
        ForbiddenUrlFragments = @(
            "tmp_pilot",
            "tmp_multi_client_test",
            "tmp_gui_stage5",
            "tmp_dev"
        )
    }
}

function Get-TmpLoadContainerId {
    param(
        [Parameter(Mandatory = $true)]
        [string] $ContainerName
    )
    if ($ContainerName -ne "tmp-load-pg") {
        throw "Refusing to resolve any container other than tmp-load-pg."
    }
    $ids = @(docker ps -aq --filter "name=^tmp-load-pg$")
    if ($LASTEXITCODE -ne 0) {
        throw "docker ps failed while looking up tmp-load-pg."
    }
    if ($ids.Count -eq 0) {
        return $null
    }
    if ($ids.Count -gt 1) {
        throw "More than one container matches ^tmp-load-pg$. Stop and inspect manually."
    }
    return [string]$ids[0]
}

function Read-TmpLoadEnvFile {
    param(
        [Parameter(Mandatory = $true)]
        [string] $Path
    )
    if (-not (Test-Path -LiteralPath $Path)) {
        throw "Load-test credentials file not found: $Path"
    }
    $map = @{}
    $utf8Bom = [char]65279
    Get-Content -LiteralPath $Path -Encoding UTF8 | ForEach-Object {
        $line = $_.Trim().TrimStart($utf8Bom)
        if ($line -eq "" -or $line.StartsWith("#")) {
            return
        }
        $idx = $line.IndexOf("=")
        if ($idx -lt 1) {
            return
        }
        $key = $line.Substring(0, $idx).Trim()
        $val = $line.Substring($idx + 1)
        $map[$key] = $val
    }
    return $map
}
