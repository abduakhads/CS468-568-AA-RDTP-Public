# RDTP Client
CS468-568-AA Project 2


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
- `maxWindowSize`: Maximum sliding window size (default: 20)
- `currentWindowSize`: Initial window size (default: 5)

`ConnectionStatistics.java`:
- `MIN_RTO`: Minimum timeout (default: 200ms)
- `MAX_RTO`: Maximum timeout (default: 3000ms)
- `INITIAL_RTO`: Starting timeout (default: 1000ms)

`FileDownloadManager.java`:
- `CHUNK_SIZE`: Bytes per request (default: 1000, max allowed by server)
- `MAX_RETRIES`: Maximum retry attempts (default: 10)

