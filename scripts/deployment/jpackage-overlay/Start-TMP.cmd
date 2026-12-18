@echo off
setlocal

rem Primary launcher on the main TMP workstation (inside dist\jpackage\TMP).
rem Starts existing Docker PostgreSQL (tmp-stage5-pg), then run-tmp-pilot.ps1.

cd /d "%~dp0"

set "APP_EXE=%~dp0TMP.exe"
set "HOST_PS1=%~dp0Start-TMP-Host.ps1"
set "PS51=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"

if not exist "%APP_EXE%" (
    echo [ERROR] TMP.exe was not found next to this launcher.
    echo Expected: "%APP_EXE%"
    goto :failed
)

if not exist "%HOST_PS1%" (
    echo [ERROR] Start-TMP-Host.ps1 was not found.
    echo Expected: "%HOST_PS1%"
    goto :failed
)

if not exist "%PS51%" (
    echo [ERROR] Windows PowerShell 5.1 was not found.
    goto :failed
)

"%PS51%" -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%HOST_PS1%"
set "RESULT=%ERRORLEVEL%"
if not "%RESULT%"=="0" goto :failed
exit /b 0

:failed
echo.
echo TMP was not started. See messages above.
pause
exit /b 1