# Static layout checks for TMP client ZIP (extract simulation, no GUI install).
# Usage: powershell -ExecutionPolicy Bypass -File .\scripts\deployment\verify-tmp-client-package-layout.ps1

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$zipPath = Join-Path $repoRoot "dist\release\TMP-Client-Windows-x64.zip"
$clientSrc = Join-Path $PSScriptRoot "client-package"
$extract = Join-Path $env:TEMP ("tmp-client-verify-" + [Guid]::NewGuid().ToString("N"))

if (-not (Test-Path -LiteralPath $zipPath)) {
    throw "ZIP not found: $zipPath. Run build-tmp-client-release.ps1 first."
}

try {
    Expand-Archive -LiteralPath $zipPath -DestinationPath $extract -Force
    . (Join-Path $clientSrc "_TmpClientCommon.ps1")
    Test-TmpClientPackageRoot -Root $extract

    $packageRoot = Get-TmpClientPackageRoot -ExplicitPackageRoot $extract
    if ($packageRoot -ne (Resolve-TmpClientAbsoluteDirectory -Path $extract)) {
        throw "PackageRoot resolution mismatch."
    }

    $simInstall = Join-Path $extract "SIM-InstallRoot"
    [void](New-Item -ItemType Directory -Path $simInstall)
    $items = @(
        "TMP.exe", "TMP.ico", "app", "runtime",
        "Start-TMP.cmd", "Start-TMP.ps1", "_TmpClientCommon.ps1",
        "Install-TMP.cmd", "Install-TMP.ps1", "README.txt"
    )
    foreach ($name in $items) {
        Copy-Item -LiteralPath (Join-Path $packageRoot $name) -Destination $simInstall -Recurse -Force
    }
    Test-TmpClientInstallRoot -Root $simInstall
    if (Test-Path -LiteralPath (Join-Path $simInstall "Install-TMP.ps1")) {
        Test-TmpClientPackageRoot -Root $simInstall
    }

    $obsolete = @("Setup-TMP-Remote-Test.ps1", "Start-TMP-Remote-Test.cmd", "Start-TMP-Remote-Test.ps1")
    foreach ($name in $obsolete) {
        if (Test-Path -LiteralPath (Join-Path $extract $name)) {
            throw "Obsolete file in ZIP: $name"
        }
    }

    foreach ($ps1 in Get-ChildItem -LiteralPath $extract -Filter "*.ps1" -Recurse) {
        $raw = Get-Content -LiteralPath $ps1.FullName -Raw -Encoding UTF8
        if ($raw -match '(?i)TMP_DB_PASSWORD\s*=') {
            throw "Forbidden secret pattern in $($ps1.Name)"
        }
    }

    Write-Host "TMP client package layout verification: PASS"
    Write-Host "Extracted to: $extract"
} finally {
    if (Test-Path -LiteralPath $extract) {
        Remove-Item -LiteralPath $extract -Recurse -Force -ErrorAction SilentlyContinue
    }
}