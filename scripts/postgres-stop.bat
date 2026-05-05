@echo off
REM Stop the BraqIT Postgres container (data is preserved in the named volume).
setlocal
if "%DOCKER_CONTEXT%"=="" set DOCKER_CONTEXT=default
set CONTAINER=braqit-pg

for /f %%i in ('docker ps -q -f "name=^%CONTAINER%$"') do set RUNNING=%%i
if not defined RUNNING (
    echo [OK] %CONTAINER% is not running.
    exit /b 0
)

echo [..] Stopping %CONTAINER% ...
docker stop %CONTAINER% >nul
echo [OK] Stopped. Data volume braqit-pgdata is preserved.
endlocal
