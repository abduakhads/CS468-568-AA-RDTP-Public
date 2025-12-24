# RDTP Client
CS468-568-AA Project 2

<p align="center">
  <img src="./docs/4.png" alt="Architecture Diagram" />
</p>

## Flow Diagram
```mermaid
sequenceDiagram
    actor User
    participant Client as RDTPClient
    participant Manager as FileDownloadManager
    participant Conn as Connection (Pool)
    participant Server as Remote Server

    User->>Client: Run Application
    Client->>Conn: Connect & Get File List
    Conn->>Server: Request File List
    Server-->>Conn: Return File List
    Conn-->>Client: List of Files
    Client->>User: Display Files

    User->>Client: Select File
    Client->>Conn: Get File Size
    Conn->>Server: Request Size
    Server-->>Conn: Return Size

    Client->>Manager: Start Download(FileID, Size)
    activate Manager
    Manager->>Manager: Create Chunks (1000 bytes)

    loop Download Loop
        Manager->>Conn: Request Chunk(Start, End)
        Conn->>Server: UDP Request
        Server-->>Conn: UDP Data
        Conn-->>Manager: Chunk Received
    end

    Manager->>Manager: Assemble File
    Manager-->>Client: Download Complete
    deactivate Manager

    Client->>User: Show Success & MD5
```

## Structure

---
```
CS468-568-AA-RDTP/
├── src/main/java/
│   ├── client/
│   │   ├── RDTPClient.java           # Main client entry point
│   │   ├── Connection.java           # Single UDP connection handler
│   │   ├── ConnectionStatistics.java # Performance metrics tracker
│   │   ├── FileChunk.java            # File chunk representation
│   │   └── FileDownloadManager.java  # Download orchestrator
│   ├── model/
│   │   ├── RequestType.java          # Request packet structure
│   │   ├── ResponseType.java         # Response packet structure
│   │   ├── FileDescriptor.java       # File metadata
│   │   ├── FileListResponseType.java # File list response
│   │   ├── FileSizeResponseType.java # File size response
│   │   └── FileDataResponseType.java # File data response
│   └── util/
│       ├── ConsoleUI.java            # User interface
│       └── MD5Calculator.java        # MD5 checksum utility
├── src/main/resources/
│   └── logback.xml                   # Logging configuration
├── pom.xml                           # Maven configuration
├── build.sh                          # Build script
├── run.sh                            # Run script
└── README.md                         # .
```

## Spin Up
---
### Option 1: easiest RUN via Docker
```bash
chmod +x docker_start.sh

./docker_start.sh 127.0.0.1:5000 127.0.0.1:5001

```
---
### Option 2:Local Build and Run need Maven and Java installed
```bash
# Step1
chmod +x build.sh 
./build.sh

# Step2:
chmod +x run.sh 
./run.sh 127.0.0.1:5000 127.0.0.1:5001

# Alternatively, you can run the jar directly
# java -jar target/rdtp-client-deps.jar 127.0.0.1:5000 127.0.0.1:5001

# the server should be running already
```

```bash
# manual checksum checks

# compile first
mvn compile -DskipTests 
# run using compiled classes
java -cp target/classes util.MD5Calculator downloads/test3.6M files/test3.6M
```
## How It Works
[]()
---
### 1. Connection Establishment

The client creates two UDP connections to the server.

### 2. File Selection
```
- Requests the file list from the server
- User selects a file
- Queries file size
```

### 3. Download Process

```
- incremental chunk requests based on scole
- Adaptive load balancing
- Monitors RTT, throughput, loss rate
- Adjusts sliding window size dynamically (idealWindowSize = (long) ((throughput * (rtt / 1000.0)) / 950) + 5;)
- Shifts work to faster connection
```

### 4. Assembly 

```
- Timeout Detection: Retransmission Timeout
- Retransmission: Lost packets are retried
- Deduplication: Handles duplicate packets
- Reordering: chunks reconstructed in correct order
- All chunks assembled in order
- File written to disk
- MD5 checksum calculated and displayed
```


### Params

`Connection.java`:
- `maxWindowSize`: Maximum sliding window size (default: 100)
- `currentWindowSize`: Initial window size (default: 10)


`FileDownloadManager.java`:
- `CHUNK_SIZE`: Bytes per request (default: 1000, max allowed by server)
- `MAX_RETRIES`: Maximum retry attempts (default: 10)


