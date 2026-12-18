@echo off
title PARKWISE - Smart Parking Management System
cd /d "%~dp0"

echo ============================================================
echo   PARKWISE - Starting Smart Parking Management System
echo ============================================================
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java JDK 17 or 21 is not installed or not in PATH.
  echo Please install Eclipse Temurin JDK 17+ and try again.
  pause
  exit /b 1
)

where mvn >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Apache Maven is not installed or not in PATH.
  echo Please install Apache Maven and add its bin folder to PATH.
  pause
  exit /b 1
)

if "%DB_URL%"=="" (
  echo [INFO] Using default local XAMPP MySQL: jdbc:mysql://localhost:3306/parkwise_db
  echo [INFO] Make sure XAMPP MySQL is running before continuing.
) else (
  echo [INFO] Using custom DB_URL environment variable.
)

echo.
echo [INFO] Building and launching PARKWISE on http://localhost:8080 ...
echo [INFO] Press Ctrl+C to stop the server.
echo.

call mvn spring-boot:run
if errorlevel 1 (
  echo.
  echo [ERROR] PARKWISE failed to start. Check that XAMPP MySQL is running
  echo         and that port 8080 is not already in use.
  pause
  exit /b 1
)

pause
