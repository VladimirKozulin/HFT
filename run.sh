#!/bin/bash

# Linux/Mac shell script to run Tinkoff HFT Parser

echo "========================================"
echo "Tinkoff HFT Parser - Unix Launcher"
echo "========================================"
echo

echo "Configuration will be read from src/main/resources/application.yml"
echo

# Check if JAR exists
if [ ! -f "target/HFT-1.0-SNAPSHOT.jar" ]; then
    echo "JAR file not found. Building project..."
    mvn clean package
    if [ $? -ne 0 ]; then
        echo "Build failed!"
        exit 1
    fi
fi

echo "Starting parser..."
echo

java -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=1 \
     -XX:+UnlockExperimentalVMOptions \
     -XX:+AlwaysPreTouch \
     -Xms2g -Xmx2g \
     -jar target/HFT-1.0-SNAPSHOT.jar

echo
echo "Parser finished."
