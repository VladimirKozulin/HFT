@echo off
REM Windows batch script to run JMH benchmarks

echo ========================================
echo Tinkoff HFT Parser - JMH Benchmarks
echo ========================================
echo.

REM Build project if needed
if not exist "target\HFT-1.0-SNAPSHOT.jar" (
    echo Building project...
    call mvn clean package
    if errorlevel 1 (
        echo Build failed!
        pause
        exit /b 1
    )
)

echo.
echo Running OrderBook Benchmark...
echo ========================================
java -jar target\HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark

echo.
echo.
echo Running Parser Benchmark...
echo ========================================
java -jar target\HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark

echo.
echo Benchmarks completed!
pause
