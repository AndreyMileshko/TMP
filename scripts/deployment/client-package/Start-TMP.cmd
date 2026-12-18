@echo off
setlocal
rem Always run from the folder that contains this CMD file (safe for Unicode paths and spaces).
cd /d "%~dp0"

set "PS51=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
set "SCRIPT=%~dp0Start-TMP.ps1"

if not exist "%PS51%" (
    echo [ERROR] Windows PowerShell 5.1 was not found.
    goto :failed
)

if not exist "%SCRIPT%" (
    echo [ERROR] Start-TMP.ps1 was not found.
    goto :failed
)

"%PS51%" -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT%"
set "RESULT=%ERRORLEVEL%"
if not "%RESULT%"=="0" goto :failed
exit /b 0

:failed
echo.
echo TMP did not start. Run Install-TMP.cmd if this is the first setup on this PC.
pause
exit /b 1