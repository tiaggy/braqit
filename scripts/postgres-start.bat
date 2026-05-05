@echo off
REM ======================================================================
REM  BraqIT - start a local Postgres container for dev/test.
REM
REM  Container : braqit-pg
REM  Image     : postgres:16-alpine
REM  Host port : 5432  (override: set BRAQIT_PG_PORT=15432)
REM  DB/user/pw: braqit / braqit / braqit  (test creds, NOT for prod)
REM  Volume    : braqit-pgdata
REM
REM  JDBC URL  : jdbc:postgresql://localhost:%BRAQIT_PG_PORT%/braqit
REM ======================================================================

setlocal

REM Force the Windows-pipe docker context. Docker Desktop sometimes leaves
REM "desktop-linux" selected even when only "default" (npipe) is reachable;
REM without this every docker call fails with "open //./pipe/...: not found".
if "%DOCKER_CONTEXT%"=="" set DOCKER_CONTEXT=default

if "%BRAQIT_PG_PORT%"=="" set BRAQIT_PG_PORT=5432
set CONTAINER=braqit-pg
set IMAGE=postgres:16-alpine
set VOLUME=braqit-pgdata

where docker >nul 2>&1
if errorlevel 1 (
    echo [ERROR] docker not found on PATH. Install Docker Desktop and re-run.
    exit /b 1
)

docker info >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker daemon is not running. Start Docker Desktop and re-run.
    exit /b 1
)

REM Already running?
set RUNNING=
for /f "usebackq" %%i in (`docker ps -q -f "name=^%CONTAINER%$" 2^>nul`) do set RUNNING=%%i
if defined RUNNING (
    echo [OK] %CONTAINER% already running on port %BRAQIT_PG_PORT%.
    goto :info
)

REM Stopped but exists?
set EXISTS=
for /f "usebackq" %%i in (`docker ps -aq -f "name=^%CONTAINER%$" 2^>nul`) do set EXISTS=%%i
if defined EXISTS (
    echo [..] Starting existing container %CONTAINER% ...
    docker start %CONTAINER% >nul
    if errorlevel 1 (
        echo [ERROR] Failed to start existing container.
        exit /b 1
    )
    goto :wait
)

REM First-time create.
echo [..] Creating container %CONTAINER% from %IMAGE% on port %BRAQIT_PG_PORT% ...
docker run -d --name %CONTAINER% -e POSTGRES_DB=braqit -e POSTGRES_USER=braqit -e POSTGRES_PASSWORD=braqit -p %BRAQIT_PG_PORT%:5432 -v %VOLUME%:/var/lib/postgresql/data --restart unless-stopped %IMAGE% >nul
if errorlevel 1 (
    echo [ERROR] docker run failed.
    exit /b 1
)

:wait
echo [..] Waiting for Postgres to accept connections ...
set TRIES=0
:waitloop
set /a TRIES+=1
docker exec %CONTAINER% pg_isready -U braqit -d braqit >nul 2>&1
if not errorlevel 1 goto :info
if %TRIES% geq 30 (
    echo [ERROR] Postgres did not become ready within 30s.
    docker logs --tail 50 %CONTAINER%
    exit /b 1
)
REM ping is the portable way to sleep ~1s when stdin may be redirected.
ping -n 2 127.0.0.1 >nul
goto :waitloop

:info
echo.
echo  ===================================================================
echo   BraqIT Postgres is up.
echo.
echo   JDBC URL : jdbc:postgresql://localhost:%BRAQIT_PG_PORT%/braqit
echo   User     : braqit
echo   Password : braqit
echo   psql     : docker exec -it %CONTAINER% psql -U braqit -d braqit
echo   Stop     : scripts\postgres-stop.bat
echo   Reset    : scripts\postgres-reset.bat   (DESTROYS data)
echo  ===================================================================

endlocal
