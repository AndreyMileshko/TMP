@echo off
setlocal
cd /d "%~dp0"

set "PS51=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
set "SCRIPT=%~dp0Install-TMP.ps1"
rem %~dp0 ends with backslash; never pass "%~dp0" inside quotes to PowerShell (escapes the closing quote).
set "TMP_CLIENT_PACKAGE_ROOT=%~dp0."
if not "%~1"=="" set "TMP_CLIENT_INSTALL_DIR=%~1"

if not exist "%PS51%" (
    echo [ERROR] Windows PowerShell 5.1 was not found.
    goto :failed
)

if not exist "%SCRIPT%" (
    echo [ERROR] Install-TMP.ps1 was not found.
    goto :failed
)

"%PS51%" -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%"
set "RESULT=%ERRORLEVEL%"
if not "%RESULT%"=="0" goto :failed
echo.
pause
exit /b 0

:failed
echo.
echo TMP installation did not complete.
pause
exit /b 1