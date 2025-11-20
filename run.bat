@echo off
REM Windows batch script to run Tinkoff HFT Parser

echo ========================================
echo Tinkoff HFT Parser - Windows Launcher
echo ========================================
echo.

echo Configuration will be read from src/main/resources/application.yml
echo.

REM Check if JAR exists
if not exist "target\HFT-1.0-SNAPSHOT.jar" (
    echo JAR file not found. Building project...
    call mvn clean package
    if errorlevel 1 (
        echo Build failed!
        pause
        exit /b 1
    )
)

echo Starting parser...
echo.

java -XX:+UseG1GC ^
     -XX:MaxGCPauseMillis=1 ^
     -XX:+UnlockExperimentalVMOptions ^
     -XX:+AlwaysPreTouch ^
     -Xms2g -Xmx2g ^
     -jar target\HFT-1.0-SNAPSHOT.jar

echo.
echo Parser finished.
pause
