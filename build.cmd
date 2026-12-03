@echo off
setlocal
cd /d "%~dp0"

set "TASKS=%*"
if "%TASKS%"=="" set "TASKS=assembleDebug"

call gradlew.bat --no-daemon --console=plain %TASKS%
exit /b %ERRORLEVEL%
