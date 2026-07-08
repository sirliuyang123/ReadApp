@echo off
setlocal
cd /d "%~dp0"

call :use_local_tools
if not exist "%~dp0Log" mkdir "%~dp0Log"
set "READAPP_LOG_DIR=%~dp0Log"

echo [ReadApp] Starting backend on http://127.0.0.1:8090 ...
call :check_backend
if "%BACKEND_READY%"=="1" (
  echo [ReadApp] Backend is already running.
) else (
  call :start_backend
)

echo [ReadApp] Starting frontend on http://127.0.0.1:8080 ...
npm.cmd run dev
exit /b %ERRORLEVEL%

:use_local_tools
for /d %%J in ("%~dp0.tools\jdk-*") do (
  if exist "%%~fJ\bin\java.exe" (
    set "JAVA_HOME=%%~fJ"
    set "PATH=%%~fJ\bin;%PATH%"
  )
)
for /d %%M in ("%~dp0.tools\apache-maven-*") do (
  if exist "%%~fM\bin\mvn.cmd" (
    set "MAVEN_HOME=%%~fM"
    set "PATH=%%~fM\bin;%PATH%"
  )
)
exit /b 0

:check_backend
set "BACKEND_READY=0"
powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $response = Invoke-WebRequest -Uri 'http://127.0.0.1:8090/api/v1/health' -UseBasicParsing -TimeoutSec 2; if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) { exit 0 } else { exit 1 } } catch { exit 1 }" >nul 2>nul
if not errorlevel 1 set "BACKEND_READY=1"
exit /b 0

:start_backend
where java >nul 2>nul
if errorlevel 1 (
  echo [ReadApp] Java was not found. Install JDK 17+ and Maven 3.9+, then run this script again.
  echo [ReadApp] Backend cannot start without Java. Word/PDF parsing and conversion need http://127.0.0.1:8090.
  exit /b 0
)

if exist "backend\mvnw.cmd" (
  start "ReadApp Backend" cmd /k "cd /d ""%~dp0backend"" && mvnw.cmd spring-boot:run"
  exit /b 0
)

where mvn.cmd >nul 2>nul
if not errorlevel 1 (
  start "ReadApp Backend" cmd /k "cd /d ""%~dp0backend"" && mvn.cmd spring-boot:run"
  exit /b 0
)

where mvn >nul 2>nul
if not errorlevel 1 (
  start "ReadApp Backend" cmd /k "cd /d ""%~dp0backend"" && mvn spring-boot:run"
  exit /b 0
)

echo [ReadApp] Maven was not found. Install Maven 3.9+ or add mvn.cmd to PATH.
echo [ReadApp] Backend cannot start without Maven. Word/PDF parsing and conversion need http://127.0.0.1:8090.
exit /b 0
