#!/bin/bash

echo "Building..."

# Clean and package
# mvn clean package
# clean and quiet
mvn -q -DskipTests clean package

if [ $? -eq 0 ]; then
    echo ""
    echo "==================================="
    echo "Build successful!"
    echo "==================================="
    echo "./run.sh 127.0.0.1:5000 127.0.0.1:5001"
    echo ""
else
    echo ""
    echo "Build failed!"
    exit 1
fi
