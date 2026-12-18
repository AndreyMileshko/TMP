# Static checks for TMP-DEPLOY launchers (no GUI / no remote PC).
# Usage: powershell -ExecutionPolicy Bypass -File .\scripts\deployment\verify-tmp-deploy-static.ps1

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$jpackage = Join-Path $repoRoot "dist\jpackage\TMP"
$obsolete = @(
    "Setup-TMP-Remote-Test.ps1",
    "Start-TMP-Remote-Test.cmd",
    "Start-TMP-Remote-Test.ps1",
    "Start-TMP-Pilot.cmd",
    "Start-TMP-Test.cmd"
)

function Assert-NoUtf8Bom {
    param([string] $Path)
    $bytes = [System.IO.File]::ReadAllBytes($Path)
    if ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF) {
        throw "UTF-8 BOM detected in $Path"
    }
}

function Assert-CmdStartsWithEchoOff {
    param([string] $Path)
    $first = Get-Content -LiteralPath $Path -TotalCount 1
    if ($first -ne "@echo off") {
        throw "First line must be '@echo off' in $Path (got: $first)"
    }
}

$failures = @()

try {
    foreach ($name in @("Start-TMP.cmd", "Start-TMP-Host.ps1")) {
        $p = Join-Path $jpackage $name
        if (-not (Test-Path -LiteralPath $p)) {
            throw "Missing jpackage overlay file: $name"
        }
    }
    foreach ($name in $obsolete) {
        if (Test-Path -LiteralPath (Join-Path $jpackage $name)) {
            throw "Obsolete file still present in jpackage: $name"
        }
    }
    $hostCmd = Join-Path $jpackage "Start-TMP.cmd"
    Assert-NoUtf8Bom -Path $hostCmd
    Assert-CmdStartsWithEchoOff -Path $hostCmd

    $hostPs1 = Join-Path $jpackage "Start-TMP-Host.ps1"
    $parser = [System.Management.Automation.Language.Parser]::ParseFile(
        $hostPs1, [ref]$null, [ref]$null)
    if ($null -eq $parser) {
        throw "PowerShell parse failed: Start-TMP-Host.ps1"
    }
    $hostText = Get-Content -LiteralPath $hostPs1 -Raw -Encoding UTF8
    if ($hostText -match 'Test-Tmp(Host|Client)SingleInstance') {
        throw "Single-instance launcher guard must not remain in dist overlay Start-TMP-Host.ps1."
    }

    foreach ($rel in @(
        "scripts\deployment\Ensure-TmpPilotPostgres.ps1",
        "scripts\deployment\client-package\Install-TMP.ps1",
        "scripts\deployment\client-package\Start-TMP.ps1",
        "scripts\deployment\client-package\_TmpClientCommon.ps1",
        "scripts\deployment\jpackage-overlay\Start-TMP-Host.ps1"
    )) {
        $path = Join-Path $repoRoot $rel
        $errors = $null
        $null = [System.Management.Automation.Language.Parser]::ParseFile($path, [ref]$null, [ref]$errors)
        if ($errors -and $errors.Count -gt 0) {
            throw "Parse errors in ${rel}: $($errors[0].Message)"
        }
        $text = Get-Content -LiteralPath $path -Raw -Encoding UTF8
        if ($text -match 'Test-Tmp(Host|Client)SingleInstance') {
            throw "Single-instance launcher guard must not remain in ${rel}."
        }
    }

    Write-Host "TMP-DEPLOY static verification: PASS"
} catch {
    Write-Host "TMP-DEPLOY static verification: FAIL - $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}