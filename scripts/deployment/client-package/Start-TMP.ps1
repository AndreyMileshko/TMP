# Launch installed TMP client against remote tmp_pilot (Flyway off, no bootstrap env).

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$scriptDir = if ([string]::IsNullOrWhiteSpace($PSScriptRoot)) {
    Split-Path -Parent $MyInvocation.MyCommand.Path
} else {
    $PSScriptRoot
}
. (Join-Path $scriptDir "_TmpClientCommon.ps1")

function Invoke-TmpClientStart {
    $root = Get-TmpClientInstallRoot -ScriptRoot $scriptDir
    Test-TmpClientInstallRoot -Root $root
    $exe = Join-Path $root "TMP.exe"
    $config = Import-TmpClientConfig

    $serverHost = [string]$config["SERVER_HOST"]
    $serverPort = [int]$config["SERVER_PORT"]
    if (-not (Test-TmpClientServerReachable -ServerHost $serverHost -ServerPort $serverPort)) {
        Write-Host @"
Cannot reach the TMP database server at ${serverHost}:${serverPort}.
Check network connection, VPN, server IP/DNS, and Windows Firewall on the main computer.
Run Install-TMP.cmd again if the server address changed.
"@
        exit 3
    }

    $secure = Open-TmpClientDbPasswordSecure
    $jdbc = Get-TmpClientJdbcUrl -Config $config
    $user = [string]$config["DB_USERNAME"]
    $plain = $null
    $startInfo = $null
    try {
        $plain = ConvertFrom-TmpClientSecureString -Secure $secure
        $startInfo = New-Object System.Diagnostics.ProcessStartInfo
        $startInfo.FileName = $exe
        $startInfo.WorkingDirectory = $root
        $startInfo.UseShellExecute = $false
        $startInfo.EnvironmentVariables["TMP_DB_URL"] = $jdbc
        $startInfo.EnvironmentVariables["TMP_DB_USERNAME"] = $user
        $startInfo.EnvironmentVariables["TMP_DB_PASSWORD"] = $plain
        $startInfo.EnvironmentVariables["SPRING_FLYWAY_ENABLED"] = "false"
        foreach ($name in @(
            "TMP_SECURITY_BOOTSTRAP_ADMIN_LOGIN",
            "TMP_SECURITY_BOOTSTRAP_ADMIN_DISPLAY_NAME",
            "TMP_SECURITY_BOOTSTRAP_ADMIN_PASSWORD"
        )) {
            if ($startInfo.EnvironmentVariables.ContainsKey($name)) {
                [void]$startInfo.EnvironmentVariables.Remove($name)
            }
        }

        $proc = New-Object System.Diagnostics.Process
        $proc.StartInfo = $startInfo
        if (-not $proc.Start()) {
            throw "Failed to start TMP.exe."
        }
        if ($startInfo.EnvironmentVariables.ContainsKey("TMP_DB_PASSWORD")) {
            [void]$startInfo.EnvironmentVariables.Remove("TMP_DB_PASSWORD")
        }
        $plain = $null
        Write-Host "TMP started (PID=$($proc.Id)). Sign in with your TMP user account."
    } finally {
        if ($null -ne $secure) { $secure.Dispose() }
        $plain = $null
        if ($null -ne $startInfo -and $startInfo.EnvironmentVariables.ContainsKey("TMP_DB_PASSWORD")) {
            [void]$startInfo.EnvironmentVariables.Remove("TMP_DB_PASSWORD")
        }
        Clear-TmpClientProcessEnvironment
    }
}

Invoke-TmpClientStart