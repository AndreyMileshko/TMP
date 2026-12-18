# Build dist/release/TMP-Client-Windows-x64.zip from dist/jpackage/TMP + client scripts.
# Usage (repo root):
#   powershell -ExecutionPolicy Bypass -File .\scripts\deployment\build-tmp-client-release.ps1

[CmdletBinding()]
param()

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$jpackageDir = Join-Path $repoRoot "dist\jpackage\TMP"
$clientSrc = Join-Path $PSScriptRoot "client-package"
$releaseDir = Join-Path $repoRoot "dist\release"
$zipPath = Join-Path $releaseDir "TMP-Client-Windows-x64.zip"
$staging = Join-Path $env:TEMP ("tmp-client-staging-" + [Guid]::NewGuid().ToString("N"))

$obsolete = @(
    "Setup-TMP-Remote-Test.ps1",
    "Start-TMP-Remote-Test.cmd",
    "Start-TMP-Remote-Test.ps1",
    "Start-TMP-Pilot.cmd",
    "Start-TMP-Host.ps1"
)

function Test-NoSecretsInFile {
    param([string] $Path)
    $text = Get-Content -LiteralPath $Path -Raw -Encoding UTF8
    if ($text -match '(?i)TMP_DB_PASSWORD\s*=') {
        throw "Forbidden secret pattern in $Path"
    }
}

try {
    if (-not (Test-Path -LiteralPath $jpackageDir)) {
        throw "jpackage output missing: $jpackageDir. Build with: mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests"
    }
    foreach ($name in @("TMP.exe", "app", "runtime")) {
        if (-not (Test-Path -LiteralPath (Join-Path $jpackageDir $name))) {
            throw "jpackage incomplete: missing $name"
        }
    }

    if (-not (Test-Path -LiteralPath $releaseDir)) {
        [void](New-Item -ItemType Directory -Path $releaseDir)
    }

    if (Test-Path -LiteralPath $staging) {
        Remove-Item -LiteralPath $staging -Recurse -Force
    }
    [void](New-Item -ItemType Directory -Path $staging)

    Copy-Item -LiteralPath (Join-Path $jpackageDir "TMP.exe") -Destination $staging
    if (Test-Path -LiteralPath (Join-Path $jpackageDir "TMP.ico")) {
        Copy-Item -LiteralPath (Join-Path $jpackageDir "TMP.ico") -Destination $staging
    }
    Copy-Item -LiteralPath (Join-Path $jpackageDir "app") -Destination $staging -Recurse
    Copy-Item -LiteralPath (Join-Path $jpackageDir "runtime") -Destination $staging -Recurse

    $clientFiles = @(
        "Install-TMP.cmd", "Install-TMP.ps1", "Start-TMP.cmd", "Start-TMP.ps1",
        "_TmpClientCommon.ps1", "README.txt"
    )
    foreach ($name in $clientFiles) {
        $src = Join-Path $clientSrc $name
        if (-not (Test-Path -LiteralPath $src)) {
            throw "Client template missing: $name"
        }
        Copy-Item -LiteralPath $src -Destination $staging
        if ($name -match '\.(ps1|cmd|txt)$') {
            Test-NoSecretsInFile -Path (Join-Path $staging $name)
        }
    }

    foreach ($name in $obsolete) {
        $bad = Join-Path $staging $name
        if (Test-Path -LiteralPath $bad) {
            throw "Obsolete file must not be in client package: $name"
        }
    }

    . (Join-Path $clientSrc "_TmpClientCommon.ps1")
    Test-TmpClientPackageRoot -Root $staging

    $installOnly = Join-Path $env:TEMP ("tmp-client-install-root-" + [Guid]::NewGuid().ToString("N"))
    [void](New-Item -ItemType Directory -Path $installOnly)
    $copyNames = @(
        "TMP.exe", "TMP.ico", "app", "runtime",
        "Start-TMP.cmd", "Start-TMP.ps1", "_TmpClientCommon.ps1",
        "Install-TMP.cmd", "Install-TMP.ps1", "README.txt"
    )
    foreach ($name in $copyNames) {
        Copy-Item -LiteralPath (Join-Path $staging $name) -Destination $installOnly -Recurse -Force
    }
    Test-TmpClientInstallRoot -Root $installOnly
    Remove-Item -LiteralPath $installOnly -Recurse -Force -ErrorAction SilentlyContinue

    if (Test-Path -LiteralPath $zipPath) {
        Remove-Item -LiteralPath $zipPath -Force
    }
    $archiveItems = @(Get-ChildItem -LiteralPath $staging)
    Compress-Archive -Path $archiveItems.FullName -DestinationPath $zipPath -CompressionLevel Optimal

    $hash = (Get-FileHash -LiteralPath $zipPath -Algorithm SHA256).Hash
    $manifestPath = Join-Path $releaseDir "TMP-Client-Windows-x64.sha256.txt"
    @(
        "$hash  TMP-Client-Windows-x64.zip",
        "built_utc=$(Get-Date).ToUniversalTime().ToString('o')",
        "source_jpackage=$jpackageDir"
    ) | Set-Content -LiteralPath $manifestPath -Encoding UTF8

    Write-Host "Client ZIP: $zipPath"
    Write-Host "SHA-256: $hash"
    Write-Host "Manifest: $manifestPath"
} finally {
    if (Test-Path -LiteralPath $staging) {
        Remove-Item -LiteralPath $staging -Recurse -Force -ErrorAction SilentlyContinue
    }
}