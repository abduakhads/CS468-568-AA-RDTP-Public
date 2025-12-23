#!/bin/bash

# Build the Docker image
echo "Building Docker image..."
docker build -t rdtp-client .

if [ $? -ne 0 ]; then
    echo "Docker build failed!"
    exit 1
fi

# Check if arguments are provided
if [ $# -lt 2 ]; then
    echo "Usage: ./docker_start.sh <server:port1> <server:port2>"
    echo "Example: ./docker_start.sh 127.0.0.1:5000 127.0.0.1:5001"
    exit 1
fi

# Create downloads directory if it doesn't exist
mkdir -p downloads

# Run the Docker container
echo "Starting RDTP Client in Docker..."
# --network host is used to allow connection to localhost servers
# -v maps the local downloads folder to the container's downloads folder
# --add-host=host.docker.internal:host-gateway allows access to host via host.docker.internal
docker run -it --rm \
    --network host \
    --add-host=host.docker.internal:host-gateway \
    -v "$(pwd)/downloads:/app/downloads" \
    rdtp-client "$@"

