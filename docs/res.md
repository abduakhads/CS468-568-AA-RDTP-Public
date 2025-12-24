## test 2

```
Download Time: 12.24 seconds
MD5 Hash: cf22080e5e76583b74df334ec980585b

File Information:
File Size:         1,184,729 bytes (1.13 MB)
Total Downloaded:  1,184,729 bytes
Total Requested:   1,337,729 bytes
Efficiency:        88.56%

Performance:
Total Requests:    1,340
Average Throughput: 0.09 MB/s

Connection Statistics:

Connection-1:
Throughput:    0.00 MB/s
Avg RTT:       101 ms
Packet Loss:   0.00%
Packets Sent:  95
Packets Rcvd:  93
Bytes:         93,000 / 93,000

Connection-2:
Throughput:    0.00 MB/s
Avg RTT:       2 ms
Packet Loss:   12.29%
Packets Sent:  1,245
Packets Rcvd:  1,092
Bytes:         1,091,729 / 1,244,729

======================================================================

```

## test 1

```

Download Time: 1.21 seconds
MD5 Hash: f8522b7d1c392c1b2fc32f4cfd832cce

File Information:
  File Size:         206,960 bytes (0.20 MB)
  Total Downloaded:  206,960 bytes
  Total Requested:   206,960 bytes
  Efficiency:        100.00%

Performance:
  Total Requests:    209
  Average Throughput: 0.16 MB/s

Connection Statistics:

  Connection-1:
    Throughput:    0.92 MB/s
    Avg RTT:       105 ms
    Packet Loss:   0.00%
    Packets Sent:  51
    Packets Rcvd:  49
    Bytes:         48,960 / 48,960

  Connection-2:
    Throughput:    0.48 MB/s
    Avg RTT:       5 ms
    Packet Loss:   0.00%
    Packets Sent:  158
    Packets Rcvd:  158
    Bytes:         158,000 / 158,000

======================================================================
```

## test 3.6M

```
Download Time: 47.89 seconds
MD5 Hash: 845122b4e10b425c6de84489cfffff5e

File Information:
  File Size:         3,554,188 bytes (3.39 MB)
  Total Downloaded:  3,554,188 bytes
  Total Requested:   3,797,188 bytes
  Efficiency:        93.60%

Performance:
  Total Requests:    3,800
  Average Throughput: 0.07 MB/s

Connection Statistics:

  Connection-1:
    Throughput:    0.01 MB/s
    Avg RTT:       101 ms
    Packet Loss:   4.11%
    Packets Sent:  1,922
    Packets Rcvd:  1,841
    Bytes:         1,841,000 / 1,920,000

  Connection-2:
    Throughput:    0.02 MB/s
    Avg RTT:       2 ms
    Packet Loss:   8.73%
    Packets Sent:  1,878
    Packets Rcvd:  1,714
    Bytes:         1,713,188 / 1,877,188

======================================================================
```

## test 3

```
======================================================================
Download Complete!
======================================================================

Download Time: 263.30 seconds
MD5 Hash: fff20b2257f1300a7d697827b29d16e5

File Information:
  File Size:         26,350,456 bytes (25.13 MB)
  Total Downloaded:  26,350,456 bytes
  Total Requested:   27,647,456 bytes
  Efficiency:        95.31%

Performance:
  Total Requests:    27,650
  Average Throughput: 0.10 MB/s

Connection Statistics:

  Connection-1:
    Throughput:    0.00 MB/s
    Avg RTT:       56 ms
    Packet Loss:   4.41%
    Packets Sent:  1,089
    Packets Rcvd:  1,039
    Bytes:         1,039,000 / 1,087,000

  Connection-2:
    Throughput:    0.00 MB/s
    Avg RTT:       76 ms
    Packet Loss:   4.70%
    Packets Sent:  26,561
    Packets Rcvd:  25,312
    Bytes:         25,311,456 / 26,560,456

======================================================================

```

## flow

```mermaid
%%{init: {
  "theme": "base",
  "themeVariables": {
    "fontFamily": "Inter, system-ui, -apple-system, 'Segoe UI', Roboto, 'Helvetica Neue', Arial",
    "primaryColor": "#0ea5a4",
    "edgeLabelBackground":"#ffffff",
    "clusterBkg":"#f8fafc",
    "secondaryColor":"#f59e0b",
    "tertiaryColor":"#6366f1",
    "lineColor":"#334155",
    "background":"#ffffff",
    "nodeBorder":"#1f2937",
    "nodeTextColor":"#0f172a"
  }
}}%%
flowchart TD
%% improved styles and classes
    classDef actor fill:#FFF1E6,stroke:#FF7043,stroke-width:2px,rx:8px,stroke-linecap:round;
    classDef client fill:#FFFBEB,stroke:#F59E0B,stroke-width:2px,rx:8px;
    classDef manager fill:#E8F8FF,stroke:#0284C7,stroke-width:2px,rx:8px;
    classDef thread fill:#FFF7ED,stroke:#FB923C,stroke-width:2px,stroke-dasharray:5 5,rx:6px;
    classDef storage fill:#F5F3FF,stroke:#7C3AED,stroke-width:2px,rx:8px;
    classDef network fill:#F0FDF4,stroke:#166534,stroke-width:2px,rx:8px;
    classDef server fill:#F1F5F9,stroke:#374151,stroke-width:2px,rx:10px,stroke-dasharray: 2 2;

%% Nodes: keep original labels and flow, add icons (Font Awesome or fallbacks)
    User(["<i class='fa fa-user' aria-hidden='true'></i><br/><b>User</b><br/><small>Actor</small>"]):::actor

    subgraph ClientApp [RDTPClient Application]
        direction TB
        CLI(["<i class='fa fa-terminal'></i><br/><b>ConsoleUI / Main</b>"]):::client
        Setup(["<i class='fa fa-cog'></i><br/><b>Connection Setup</b><br/><small>File selection, init</small>"]):::client
        MD5(["<i class='fa fa-check-circle'></i><br/><b>MD5 Verification</b>"]):::client
    end

    subgraph FDM [FileDownloadManager]
        direction TB
        AC(["<b>allChunks<br/>(Map)</b>"]):::storage
        PQ(["<b>pendingQueue<br/>(Queue)</b>"]):::storage
        CC(["<b>completedChunks<br/>(Map)</b>"]):::storage
        FC(["<b>failedChunks<br/>(Set)</b>"]):::storage

        subgraph T_RL [Thread: Request Loop]
            RL(["<i class='fa fa-play-circle'></i><br/><b>Request Logic</b>"]):::thread
        end

        subgraph T_CL [Thread: Collect Loop]
            CL(["<i class='fa fa-inbox'></i><br/><b>Collect Logic</b>"]):::thread
        end
    end

    subgraph ConnLayer [Connection Layer]
        direction TB
        subgraph C1_Box ["Connection 1"]
            C1(["<i class='fa fa-plug'></i><br/><b>Socket IO</b>"]):::network
            C1_Q(["<b>Rx Queue</b>"]):::storage
        end

        subgraph C2_Box ["Connection 2"]
            C2(["<i class='fa fa-plug'></i><br/><b>Socket IO</b>"]):::network
            C2_Q(["<b>Rx Queue</b>"]):::storage
        end
    end

    Server(["<i class='fa fa-server'></i><br/><b>Remote Server</b>"]):::server

%% Relationships / flow (semantics unchanged)
    User -->|starts| CLI
    CLI --> Setup
    Setup -- "Init (File size, metadata)" --> FDM
    Setup -- "Create sockets" --> ConnLayer

    FDM -- "1. Split file into chunks" --> AC
    AC -- "Init chunks ->" --> PQ

    PQ -- "2. Poll pendingQueue" --> RL
    RL -- "3. Request chunk ->" --> C1
    RL -- "3. Request chunk ->" --> C2

    C1 <-->|"UDP Packet"| Server
    C2 <-->|"UDP Packet"| Server

    C1 -- "4. Enqueue response" --> C1_Q
    C2 -- "4. Enqueue response" --> C2_Q

    C1_Q -- "5. Poll responses" --> CL
    C2_Q -- "5. Poll responses" --> CL

    CL -- "6a. Success" --> CC
    CL -- "6b. Retry (re-queue)" --> PQ
    CL -- "6c. Fail (max retries)" --> FC

    CC -.->|"7. Check complete"| MD5
    MD5 -->|"8. Finish"| CLI

%% Edge styles for better readability
    linkStyle default stroke:#94A3B8,stroke-width:2px,fill:none
    linkStyle 2 stroke-dasharray: 4 2
```