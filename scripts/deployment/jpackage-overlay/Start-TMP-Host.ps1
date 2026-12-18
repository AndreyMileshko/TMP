# Host launcher: Docker tmp-stage5-pg + scripts/pilot/run-tmp-pilot.ps1 (localhost tmp_pilot).

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Get-TmpHostProjectRoot {
    param([Parameter(Mandatory = $true)][string] $BuildDir)
    $root = Resolve-Path (Join-Path $BuildDir "..\..\..") -ErrorAction Stop
    return $root.Path
}

function Invoke-TmpHostStart {
    $buildDir = $PSScriptRoot
    if ([string]::IsNullOrWhiteSpace($buildDir)) {
        $buildDir = (Get-Location).Path
    }

    $exe = Join-Path $buildDir "TMP.exe"
    if (-not (Test-Path -LiteralPath $exe)) {
        throw "TMP.exe was not found next to this launcher: $exe"
    }

    $repoRoot = Get-TmpHostProjectRoot -BuildDir $buildDir
    $pilotScript = Join-Path $repoRoot "scripts\pilot\run-tmp-pilot.ps1"
    $credFile = Join-Path $env:LOCALAPPDATA "TMP-Pilot\credentials.env"
    $ensurePg = Join-Path $repoRoot "scripts\deployment\Ensure-TmpPilotPostgres.ps1"

    if (-not (Test-Path -LiteralPath $pilotScript)) {
        throw @"
Pilot launcher not found: $pilotScript
Keep dist\jpackage\TMP inside the TMP Git repository.
"@
    }
    if (-not (Test-Path -LiteralPath $credFile)) {
        throw @"
Pilot credentials were not found: $credFile
This launcher does not create or modify credentials.
"@
    }
    if (-not (Test-Path -LiteralPath $ensurePg)) {
        throw "PostgreSQL helper not found: $ensurePg"
    }

    . $ensurePg
    Ensure-TmpPilotPostgres

    Write-Host ""
    Write-Host "Starting TMP Pilot (localhost:55432/tmp_pilot, Flyway disabled)."
    Write-Host ""

    Push-Location $repoRoot
    try {
        & $pilotScript
        $code = $LASTEXITCODE
        if ($code -ne 0) {
            exit $code
        }
    } finally {
        Pop-Location
    }
}

Invoke-TmpHostStart