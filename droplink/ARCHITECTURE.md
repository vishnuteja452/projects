# DropLink Architecture

DropLink follows a clean, layered Core Java architecture that separates presentation (Swing), business services, security validation, networking, and persistence.

## Layer Overview

```
+-------------------------------------------------------------------+
|                         UI Layer (Swing)                          |
|  MainFrame, DashboardPanel, SendPanel, ReceivePanel,              |
|  DevicesPanel, HistoryPanel, SettingsPanel, IncomingTransferDialog|
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                         Service Layer                             |
|  TransferService, FileService, ChecksumService,                   |
|  DeviceService, HistoryService, SettingsService                   |
+-------------------------------------------------------------------+
            |                                       |
            v                                       v
+------------------------------+     +------------------------------+
|       Security Layer         |     |       Network Layer          |
|  FileValidator               |     |  FileTransferServer (TCP)    |
|  TransferValidator           |     |  FileTransferClient (TCP)    |
+------------------------------+     |  NetworkDiscovery (UDP)      |
                                     |  NetworkProtocol             |
                                     |  ConnectionManager           |
                                     +------------------------------+
                                                    |
                                                    v
+-------------------------------------------------------------------+
|                     Models, Config & Utilities                    |
|  Device, Transfer, TransferFile, TransferRequest, HistoryEntry    |
|  AppConfig, NetworkConfig, FileUtils, NetworkUtils, FormatUtils   |
+-------------------------------------------------------------------+
```

## Key Architectural Decisions

1. **Streaming I/O Everywhere**: Neither the sender nor the receiver loads full files into memory. Both `ChecksumService` and `FileTransferClient` / `FileTransferServer` stream through configurable buffers (default 64 KB) using `BufferedInputStream` and `BufferedOutputStream`.
2. **Thread Isolation & EDT Safety**:
   - TCP server acceptance runs on a dedicated daemon thread (`droplink-tcp-acceptor`) dispatching each peer connection to a worker thread bounded by a `Semaphore` (`maxSimultaneousTransfers`).
   - Outgoing transfers execute on a fixed `ExecutorService` (`droplink-send-worker`).
   - All Swing updates marshal onto the Event Dispatch Thread (`SwingUtilities.invokeLater` / `SwingUtilities.invokeAndWait`).
3. **Explicit Binary Framing (No Java Serialization)**: `NetworkProtocol` uses deterministic `DataInputStream` / `DataOutputStream` frames with bounded string/payload checks rather than `ObjectInputStream`, avoiding Java deserialization vulnerabilities.
4. **Atomic File Commit**: Incoming files stream to hidden `.part` temporary files in the destination directory and are only moved (`Files.move`) into their final target path after SHA-256 verification succeeds. Incomplete or corrupted `.part` files are deleted in `finally` cleanup.
5. **Local JSON Persistence**: `SettingsService` and `HistoryService` persist state to `~/.droplink/settings.json` and `~/.droplink/history.json` using Jackson without external database dependencies.
