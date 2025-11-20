#!/bin/bash

# Linux/Mac shell script to run JMH benchmarks

echo "========================================"
echo "Tinkoff HFT Parser - JMH Benchmarks"
echo "========================================"
echo

# Build project if needed
if [ ! -f "target/HFT-1.0-SNAPSHOT.jar" ]; then
    echo "Building project..."
    mvn clean package
    if [ $? -ne 0 ]; then
        echo "Build failed!"
        exit 1
    fi
fi

echo
echo "Running OrderBook Benchmark..."
echo "========================================"
java -jar target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark

echo
echo
echo "Running Parser Benchmark..."
echo "========================================"
java -jar target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark

echo
echo "Benchmarks completed!"
