# One-time (or upgrade) install for TMP Windows client package.

[CmdletBinding()]
param(
    [string] $PackageRoot,
    [string] $InstallDir
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$scriptDir = if ([string]::IsNullOrWhiteSpace($PSScriptRoot)) {
    Split-Path -Parent $MyInvocation.MyCommand.Path
} else {
    $PSScriptRoot
}
. (Join-Path $scriptDir "_TmpClientCommon.ps1")

function Copy-TmpClientApplicationFiles {
    param(
        [Parameter(Mandatory = $true)][string] $SourceRoot,
        [Parameter(Mandatory = $true)][string] $TargetRoot
    )
    $running = @(Get-Process -Name TMP -ErrorAction SilentlyContinue)
    $skipExe = $running.Count -gt 0

    if (-not (Test-Path -LiteralPath $TargetRoot)) {
        [void](New-Item -ItemType Directory -Path $TargetRoot)
    }

    $items = @(
        "TMP.ico", "app", "runtime",
        "Start-TMP.cmd", "Start-TMP.ps1", "_TmpClientCommon.ps1",
        "Install-TMP.cmd", "Install-TMP.ps1", "README.txt"
    )
    if (-not $skipExe) {
        $items = @("TMP.exe") + $items
    } elseif (Test-Path -LiteralPath (Join-Path $TargetRoot "TMP.exe")) {
        Write-Host "TMP is running: TMP.exe was not overwritten."
    } else {
        $items = @("TMP.exe") + $items
    }

    foreach ($name in $items) {
        $src = Join-Path $SourceRoot $name
        $dst = Join-Path $TargetRoot $name
        if (-not (Test-Path -LiteralPath $src)) {
            throw "Missing package file: $name"
        }
        if (Test-Path -LiteralPath $dst -PathType Container) {
            Remove-Item -LiteralPath $dst -Recurse -Force
        } elseif (Test-Path -LiteralPath $dst) {
            Remove-Item -LiteralPath $dst -Force
        }
        Copy-Item -LiteralPath $src -Destination $TargetRoot -Recurse -Force
    }
}

function Invoke-TmpClientInstall {
    Assert-TmpClientWindowsX64
    $packageRoot = Get-TmpClientPackageRoot -ExplicitPackageRoot $PackageRoot -CallerScriptRoot $scriptDir
    Test-TmpClientPackageRoot -Root $packageRoot

    $installDir = Get-TmpClientDefaultInstallDirectory -ExplicitInstallDir $InstallDir
    Assert-TmpClientLocalPath -Path $installDir

    Write-Host ""
    Write-Host "TMP client setup"
    Write-Host "Package folder: $packageRoot"
    Write-Host "Install folder: $installDir"

    $c = Get-TmpClientConstants
    $existingConfig = $null
    $configPath = Get-TmpClientConfigPath
    $secretPath = Get-TmpClientSecretPath
    $hasSecret = Test-Path -LiteralPath $secretPath
    if (Test-Path -LiteralPath $configPath) {
        try { $existingConfig = Import-TmpClientConfig } catch { $existingConfig = $null }
    }

    Write-Host ""
    Write-Host "Enter the network name or IP address of the main TMP computer."
    Write-Host "Do not use localhost on this PC."
    $defaultHost = if ($null -ne $existingConfig) { [string]$existingConfig["SERVER_HOST"] } else { "" }
    $hostPrompt = if ([string]::IsNullOrWhiteSpace($defaultHost)) { "TMP server host" } else { "TMP server host [$defaultHost]" }
    $serverHost = Read-Host $hostPrompt
    if ([string]::IsNullOrWhiteSpace($serverHost)) { $serverHost = $defaultHost }
    while ([string]::IsNullOrWhiteSpace($serverHost)) {
        $serverHost = Read-Host "TMP server host (required)"
    }

    $defaultPort = if ($null -ne $existingConfig -and $existingConfig.ContainsKey("SERVER_PORT")) {
        [string]$existingConfig["SERVER_PORT"]
    } else {
        $c.DefaultPort
    }
    $portPrompt = "PostgreSQL port [$defaultPort]"
    $portInput = Read-Host $portPrompt
    $serverPort = if ([string]::IsNullOrWhiteSpace($portInput)) { $defaultPort } else { $portInput.Trim() }
    if ($serverPort -notmatch '^\d+$') {
        throw "Invalid port: $serverPort"
    }

    Write-Host ""
    Write-Host "Database: $($c.DbName), application role: $($c.DbUsername)."
    if ($hasSecret) {
        Write-Host "Leave database password empty to keep the saved password for this Windows user."
    }
    Write-Host "Enter the database password for role $($c.DbUsername) (input hidden)."
    $secure = Read-Host -AsSecureString -Prompt "Database password"
    if ($secure.Length -lt 1) {
        if (-not $hasSecret) {
            throw "Database password is empty and no saved password exists."
        }
        Write-Host "Keeping existing saved database password."
    }

    try {
        Copy-TmpClientApplicationFiles -SourceRoot $packageRoot -TargetRoot $installDir
        Save-TmpClientConfig -InstallDir $installDir -ServerHost $serverHost -ServerPort $serverPort
        if ($secure.Length -gt 0) {
            Save-TmpClientDbPassword -Password $secure
        }
    } finally {
        if ($null -ne $secure) { $secure.Dispose() }
    }

    $reachable = Test-TmpClientServerReachable -ServerHost $serverHost -ServerPort ([int]$serverPort)
    if ($reachable) {
        Write-Host "Network check: TCP port $serverPort on $serverHost is reachable."
    } else {
        Write-Host "Network check: TCP port $serverPort on $serverHost is not reachable yet."
        Write-Host "Installation saved locally. Fix network/firewall, then use the TMP shortcut."
    }

    $startCmd = Join-Path $installDir "Start-TMP.cmd"
    $icon = Join-Path $installDir "TMP.ico"
    $desktop = [Environment]::GetFolderPath("Desktop")
    $programs = [Environment]::GetFolderPath("Programs")
    $startMenuDir = Join-Path $programs "TMP"
    if (-not (Test-Path -LiteralPath $startMenuDir)) {
        [void](New-Item -ItemType Directory -Path $startMenuDir)
    }

    New-TmpClientShortcut -ShortcutPath (Join-Path $desktop "TMP.lnk") `
        -TargetCmd $startCmd -WorkingDirectory $installDir -IconPath $icon
    New-TmpClientShortcut -ShortcutPath (Join-Path $startMenuDir "TMP.lnk") `
        -TargetCmd $startCmd -WorkingDirectory $installDir -IconPath $icon

    Write-Host ""
    Test-TmpClientInstallRoot -Root $installDir

    Write-Host "Installation complete: $installDir"
    Write-Host "Package source: $packageRoot"
    Write-Host "Client settings: $(Get-TmpClientConfigDirectory)"
    Write-Host "Use the TMP shortcut on the desktop or Start menu to launch."
}

Invoke-TmpClientInstall