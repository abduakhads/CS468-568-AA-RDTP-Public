#!/bin/bash

JAR_FILE="target/rdtp-client-deps.jar"

if [ ! -f "$JAR_FILE" ]; then
    echo "JAR file not found. Building..."
    ./build.sh
    echo ""
fi

if [ $# -lt 2 ]; then
    echo "should be ./run.sh 127.0.0.1:5000 127.0.0.1:5001"
    exit 1
fi

echo "Starting RDTP Client..."
echo "Connecting to: $@"
echo ""

java -jar "$JAR_FILE" "$@"
