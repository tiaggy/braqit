@echo off
REM ----------------------------------------------------------------------
REM  WIPE the BraqIT Postgres container AND its data volume.
REM  Use after a schema change so the next start re-runs schema.sql + seed.
REM ----------------------------------------------------------------------
setlocal
if "%DOCKER_CONTEXT%"=="" set DOCKER_CONTEXT=default
set CONTAINER=braqit-pg
set VOLUME=braqit-pgdata

echo This will REMOVE container %CONTAINER% and DELETE volume %VOLUME%.
set /p CONFIRM=Type YES to continue:
if /i not "%CONFIRM%"=="YES" (
    echo Aborted.
    exit /b 1
)

docker rm -f %CONTAINER% >nul 2>&1
docker volume rm %VOLUME% >nul 2>&1
echo [OK] Container and volume removed. Run scripts\postgres-start.bat to re-create.
endlocal
