# Shared helpers for TMP Windows client install and launch (DPAPI CurrentUser).

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Get-TmpClientConstants {
    [pscustomobject]@{
        ConfigDir      = "TMP\Client"
        ConfigFileName = "client.env"
        SecretFileName = "db-password.dpapi"
        DbName         = "tmp_pilot"
        DbUsername     = "tmp_pilot_app"
        DefaultPort    = "55432"
        ProductName    = "TMP"
    }
}

function Get-TmpClientConfigDirectory {
    $local = [Environment]::GetFolderPath("LocalApplicationData")
    if ([string]::IsNullOrWhiteSpace($local)) {
        throw "LOCALAPPDATA is not available."
    }
    $full = [System.IO.Path]::GetFullPath((Join-Path $local (Get-TmpClientConstants).ConfigDir))
    Assert-TmpClientLocalPath -Path $full
    return $full
}

function Get-TmpClientConfigPath {
    return (Join-Path (Get-TmpClientConfigDirectory) (Get-TmpClientConstants).ConfigFileName)
}

function Get-TmpClientSecretPath {
    return (Join-Path (Get-TmpClientConfigDirectory) (Get-TmpClientConstants).SecretFileName)
}

function Assert-TmpClientLocalPath {
    param([Parameter(Mandatory = $true)][string] $Path)
    if ($Path.StartsWith("\\")) {
        throw "Refusing to use a network path for TMP client data."
    }
    $root = [System.IO.Path]::GetPathRoot($Path)
    $drive = New-Object System.IO.DriveInfo($root)
    if ($drive.DriveType -eq [System.IO.DriveType]::Network) {
        throw "Refusing to use a network drive for TMP client data."
    }
}

function Assert-TmpClientWindowsX64 {
    if (-not ([Environment]::Is64BitOperatingSystem)) {
        throw "TMP client requires 64-bit Windows."
    }
    $arch = [Environment]::GetEnvironmentVariable("PROCESSOR_ARCHITECTURE")
    if ($arch -ne "AMD64" -and $arch -ne "ARM64") {
        throw "Unsupported processor architecture: $arch"
    }
}

function ConvertTo-TmpPlainBytes {
    param([Parameter(Mandatory = $true)][System.Security.SecureString] $Secure)
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secure)
    try {
        $text = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
        return ,([System.Text.Encoding]::UTF8.GetBytes($text))
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

function Protect-TmpClientBytes {
    param([Parameter(Mandatory = $true)][byte[]] $PlainBytes)
    Add-Type -AssemblyName System.Security
    return ,([System.Security.Cryptography.ProtectedData]::Protect(
        $PlainBytes, $null, [System.Security.Cryptography.DataProtectionScope]::CurrentUser))
}

function Unprotect-TmpClientBytes {
    param([Parameter(Mandatory = $true)][byte[]] $ProtectedBytes)
    Add-Type -AssemblyName System.Security
    return ,([System.Security.Cryptography.ProtectedData]::Unprotect(
        $ProtectedBytes, $null, [System.Security.Cryptography.DataProtectionScope]::CurrentUser))
}

function Set-TmpClientRestrictedAcl {
    param(
        [Parameter(Mandatory = $true)][string] $Path,
        [Parameter(Mandatory = $true)][bool] $Container
    )
    $user = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
    if ($Container) {
        & icacls.exe $Path /inheritance:r /grant:r "${user}:(OI)(CI)F" | Out-Null
    } else {
        & icacls.exe $Path /inheritance:r /grant:r "${user}:F" | Out-Null
    }
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to restrict ACL (exit $LASTEXITCODE)."
    }
}

function Save-TmpClientDbPassword {
    param([Parameter(Mandatory = $true)][System.Security.SecureString] $Password)
    if ($Password.Length -lt 1) {
        throw "Database password is empty."
    }
    $dir = Get-TmpClientConfigDirectory
    if (-not [System.IO.Directory]::Exists($dir)) {
        [void](New-Item -ItemType Directory -Path $dir)
    }
    Set-TmpClientRestrictedAcl -Path $dir -Container $true

    $file = Get-TmpClientSecretPath
    $plain = $null
    $protected = $null
    try {
        $plain = [byte[]](ConvertTo-TmpPlainBytes -Secure $Password)
        $protected = [byte[]](Protect-TmpClientBytes -PlainBytes $plain)
        [System.IO.File]::WriteAllBytes($file, $protected)
        Set-TmpClientRestrictedAcl -Path $file -Container $false
    } finally {
        if ($null -ne $plain) { [Array]::Clear($plain, 0, $plain.Length) }
        if ($null -ne $protected) { [Array]::Clear($protected, 0, $protected.Length) }
    }
}

function Open-TmpClientDbPasswordSecure {
    $path = Get-TmpClientSecretPath
    if (-not (Test-Path -LiteralPath $path)) {
        throw "Client database password is not configured. Run Install-TMP.cmd again."
    }
    $protected = [byte[]]([System.IO.File]::ReadAllBytes($path))
    $plainBytes = $null
    try {
        $plainBytes = [byte[]](Unprotect-TmpClientBytes -ProtectedBytes $protected)
        $text = [System.Text.Encoding]::UTF8.GetString($plainBytes)
        return (ConvertTo-SecureString -String $text -AsPlainText -Force)
    } finally {
        if ($null -ne $plainBytes) { [Array]::Clear($plainBytes, 0, $plainBytes.Length) }
        if ($null -ne $protected) { [Array]::Clear($protected, 0, $protected.Length) }
    }
}

function ConvertFrom-TmpClientSecureString {
    param([Parameter(Mandatory = $true)][System.Security.SecureString] $Secure)
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secure)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

function Import-TmpClientConfig {
    $path = Get-TmpClientConfigPath
    if (-not (Test-Path -LiteralPath $path)) {
        throw "Client configuration not found. Run Install-TMP.cmd from the setup package."
    }
    $map = @{}
    Get-Content -LiteralPath $path -Encoding UTF8 | ForEach-Object {
        $line = $_.Trim()
        if ($line -eq "" -or $line.StartsWith("#")) { return }
        $idx = $line.IndexOf("=")
        if ($idx -lt 1) { return }
        $map[$line.Substring(0, $idx).Trim()] = $line.Substring($idx + 1)
    }
    return $map
}

function Save-TmpClientConfig {
    param(
        [Parameter(Mandatory = $true)][string] $InstallDir,
        [Parameter(Mandatory = $true)][string] $ServerHost,
        [Parameter(Mandatory = $true)][string] $ServerPort
    )
    $c = Get-TmpClientConstants
    if ([string]::IsNullOrWhiteSpace($ServerHost)) {
        throw "Server host is required."
    }
    $hostLower = $ServerHost.Trim().ToLowerInvariant()
    if ($hostLower -eq "localhost" -or $hostLower -eq "127.0.0.1" -or $hostLower -eq "::1") {
        throw "On a remote client PC use the main computer network name or IP, not localhost."
    }
    $dir = Get-TmpClientConfigDirectory
    if (-not [System.IO.Directory]::Exists($dir)) {
        [void](New-Item -ItemType Directory -Path $dir)
    }
    Set-TmpClientRestrictedAcl -Path $dir -Container $true

    $lines = @(
        "# TMP client connection (no secrets in this file)",
        "INSTALL_DIR=$InstallDir",
        "SERVER_HOST=$($ServerHost.Trim())",
        "SERVER_PORT=$ServerPort",
        "DB_NAME=$($c.DbName)",
        "DB_USERNAME=$($c.DbUsername)"
    )
    $configPath = Get-TmpClientConfigPath
    [System.IO.File]::WriteAllLines($configPath, $lines, (New-Object System.Text.UTF8Encoding $false))
    Set-TmpClientRestrictedAcl -Path $configPath -Container $false
}

function Resolve-TmpClientAbsoluteDirectory {
    param([Parameter(Mandatory = $true)][string] $Path)
    if ([string]::IsNullOrWhiteSpace($Path)) {
        throw "Directory path is empty."
    }
    $normalized = $Path.Trim()
    # Stray quotes appear when CMD passes "%~dp0" (trailing backslash escapes the closing quote).
    $normalized = $normalized.Trim([char]0x22, [char]0x27, [char]0x201C, [char]0x201D)
    if ([string]::IsNullOrWhiteSpace($normalized)) {
        throw "Directory path is empty."
    }
    if ($normalized.Length -gt 3) {
        $normalized = $normalized.TrimEnd([char]0x5C, [char]0x2F)
    }
    return [System.IO.Path]::GetFullPath($normalized)
}

function Get-TmpClientDefaultInstallDirectory {
    param([string] $ExplicitInstallDir)

    if (-not [string]::IsNullOrWhiteSpace($ExplicitInstallDir)) {
        return (Resolve-TmpClientAbsoluteDirectory -Path $ExplicitInstallDir)
    }
    if (-not [string]::IsNullOrWhiteSpace($env:TMP_CLIENT_INSTALL_DIR)) {
        return (Resolve-TmpClientAbsoluteDirectory -Path $env:TMP_CLIENT_INSTALL_DIR)
    }

    $configPath = Get-TmpClientConfigPath
    if (Test-Path -LiteralPath $configPath) {
        try {
            $existing = Import-TmpClientConfig
            $fromConfig = [string]$existing["INSTALL_DIR"]
            if (-not [string]::IsNullOrWhiteSpace($fromConfig)) {
                return (Resolve-TmpClientAbsoluteDirectory -Path $fromConfig)
            }
        } catch {
            # use default below
        }
    }

    $local = [Environment]::GetFolderPath("LocalApplicationData")
    if ([string]::IsNullOrWhiteSpace($local)) {
        throw "LOCALAPPDATA is not available."
    }
    return (Resolve-TmpClientAbsoluteDirectory -Path (Join-Path $local "Programs\TMP"))
}

function Get-TmpClientPackageRoot {
    param(
        [string] $ExplicitPackageRoot,
        [string] $CallerScriptRoot
    )
    if (-not [string]::IsNullOrWhiteSpace($ExplicitPackageRoot)) {
        return (Resolve-TmpClientAbsoluteDirectory -Path $ExplicitPackageRoot)
    }
    if (-not [string]::IsNullOrWhiteSpace($env:TMP_CLIENT_PACKAGE_ROOT)) {
        return (Resolve-TmpClientAbsoluteDirectory -Path $env:TMP_CLIENT_PACKAGE_ROOT)
    }
    if (-not [string]::IsNullOrWhiteSpace($CallerScriptRoot)) {
        return (Resolve-TmpClientAbsoluteDirectory -Path $CallerScriptRoot)
    }
    if (-not [string]::IsNullOrWhiteSpace($PSScriptRoot)) {
        return (Resolve-TmpClientAbsoluteDirectory -Path $PSScriptRoot)
    }
    throw "Cannot resolve TMP client package root. Run Install-TMP.cmd from the extracted ZIP folder."
}

function Get-TmpClientInstallRoot {
    param([string] $ScriptRoot)
    $configPath = Get-TmpClientConfigPath
    if (Test-Path -LiteralPath $configPath) {
        try {
            $config = Import-TmpClientConfig
            $fromConfig = [string]$config["INSTALL_DIR"]
            if (-not [string]::IsNullOrWhiteSpace($fromConfig) -and (Test-Path -LiteralPath $fromConfig)) {
                return (Resolve-TmpClientAbsoluteDirectory -Path $fromConfig)
            }
        } catch {
            # fall through to script location
        }
    }
    if ([string]::IsNullOrWhiteSpace($ScriptRoot)) {
        $ScriptRoot = $PSScriptRoot
    }
    if ([string]::IsNullOrWhiteSpace($ScriptRoot)) {
        throw "Cannot resolve TMP install directory."
    }
    return (Resolve-TmpClientAbsoluteDirectory -Path $ScriptRoot)
}

function Test-TmpClientInstallRoot {
    param([Parameter(Mandatory = $true)][string] $Root)
    $rootPath = Resolve-TmpClientAbsoluteDirectory -Path $Root
    $required = @("TMP.exe", "app", "runtime", "Start-TMP.ps1", "Start-TMP.cmd", "_TmpClientCommon.ps1")
    foreach ($name in $required) {
        $p = Join-Path $rootPath $name
        if (-not (Test-Path -LiteralPath $p)) {
            throw "Installed TMP is incomplete at '$rootPath'. Missing: $name"
        }
    }
    $runtimeDll = Join-Path $rootPath "runtime\bin\java.dll"
    if (-not (Test-Path -LiteralPath $runtimeDll)) {
        throw "Installed TMP runtime is incomplete at '$rootPath'."
    }
}

function Get-TmpClientJdbcUrl {
    param([Parameter(Mandatory = $true)][hashtable] $Config)
    $hostName = [string]$Config["SERVER_HOST"]
    $port = [string]$Config["SERVER_PORT"]
    $db = [string]$Config["DB_NAME"]
    if ([string]::IsNullOrWhiteSpace($hostName) -or [string]::IsNullOrWhiteSpace($port) -or [string]::IsNullOrWhiteSpace($db)) {
        throw "Client configuration is incomplete."
    }
    return "jdbc:postgresql://${hostName}:${port}/${db}"
}

function Test-TmpClientPackageRoot {
    param([Parameter(Mandatory = $true)][string] $Root)
    $rootPath = Resolve-TmpClientAbsoluteDirectory -Path $Root
    $required = @(
        "TMP.exe", "app", "runtime", "Install-TMP.cmd", "Install-TMP.ps1",
        "Start-TMP.cmd", "Start-TMP.ps1", "_TmpClientCommon.ps1", "README.txt"
    )
    foreach ($name in $required) {
        $p = Join-Path $rootPath $name
        if (-not (Test-Path -LiteralPath $p)) {
            throw "Package is incomplete at '$rootPath'. Missing: $name"
        }
    }
    $runtimeDll = Join-Path $rootPath "runtime\bin\java.dll"
    if (-not (Test-Path -LiteralPath $runtimeDll)) {
        throw "Package runtime is incomplete at '$rootPath'."
    }
}

function Test-TmpClientServerReachable {
    param(
        [Parameter(Mandatory = $true)][string] $ServerHost,
        [Parameter(Mandatory = $true)][int] $ServerPort,
        [int] $TimeoutMs = 3000
    )
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $iar = $client.BeginConnect($ServerHost, $ServerPort, $null, $null)
        if (-not $iar.AsyncWaitHandle.WaitOne($TimeoutMs)) {
            $client.Close()
            return $false
        }
        $client.EndConnect($iar) | Out-Null
        $client.Close()
        return $true
    } catch {
        return $false
    }
}

function New-TmpClientShortcut {
    param(
        [Parameter(Mandatory = $true)][string] $ShortcutPath,
        [Parameter(Mandatory = $true)][string] $TargetCmd,
        [Parameter(Mandatory = $true)][string] $WorkingDirectory,
        [Parameter(Mandatory = $true)][string] $IconPath
    )
    $wsh = New-Object -ComObject WScript.Shell
    $sc = $wsh.CreateShortcut($ShortcutPath)
    $sc.TargetPath = $TargetCmd
    $sc.WorkingDirectory = $WorkingDirectory
    $sc.IconLocation = "$IconPath,0"
    $sc.Description = "TOP Manufacturing Platform (TMP)"
    $sc.Save()
}

function Clear-TmpClientProcessEnvironment {
    foreach ($name in @(
        "TMP_DB_URL", "TMP_DB_USERNAME", "TMP_DB_PASSWORD", "SPRING_FLYWAY_ENABLED",
        "TMP_SECURITY_BOOTSTRAP_ADMIN_LOGIN",
        "TMP_SECURITY_BOOTSTRAP_ADMIN_DISPLAY_NAME",
        "TMP_SECURITY_BOOTSTRAP_ADMIN_PASSWORD"
    )) {
        if (Test-Path -Path "Env:$name") {
            Remove-Item -Path "Env:$name"
        }
    }
}