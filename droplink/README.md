# DropLink — Peer-to-Peer Local Network File Sharing System

**DropLink** is a Core Java + Swing desktop application for direct, peer-to-peer file and folder sharing over a local Wi-Fi or LAN network without uploading files to any cloud service.

### Live Working Demo
![DropLink Live Transfer Demo](docs/demo/droplink-demo.gif)

---

## 1. Project Introduction

Transferring files between computers on the same home, office, or lab network often involves slow cloud uploads, USB drives, or size-limited messaging apps. DropLink provides a clean desktop interface backed by direct TCP sockets, UDP peer discovery, and SHA-256 cryptographic integrity verification.

## 2. Problem Statement

- Cloud storage introduces unnecessary internet round-trips, privacy exposure, and file size quotas for devices sitting on the same local network.
- Ad-hoc scripts lack incoming approval prompts, real-time progress, cancellation, path traversal protection, and checksum verification.

## 3. Project Objectives

- Transfer single files, multiple files, and nested folders directly over LAN TCP connections.
- Automatically discover nearby DropLink instances via UDP broadcast, with full manual IP:port fallback when networks block broadcast traffic.
- Stream large files using buffered I/O without loading entire files into RAM.
- Require explicit user approval on the receiver before writing any data to disk.
- Verify every transferred file using SHA-256 checksums.
- Persist settings and transfer history locally in JSON.

## 4. Features

- **Dashboard**: Live local IP address, LAN connection status, TCP receiving server status, active/completed transfer counters, quick send/receive actions, and recent transfers.
- **Device Discovery + Manual Fallback**: UDP broadcast announcements (`DROPLINK_DISCOVERY`) with automatic stale-device timeout, plus manual IP/port connection testing.
- **Send Files & Folders**: Multi-file picker, recursive folder traversal preserving relative structure, pre-send removal, and live transfer cards.
- **Receive Files with Explicit Approval**: Modal incoming transfer dialog showing sender device, IP, file list, total size, destination folder chooser, conflict resolution (`Auto-Rename`, `Skip`, `Cancel`), Accept, and Reject.
- **Real-Time Transfer Progress**: Byte-accurate progress bar, transferred/total bytes, percentage, transfer speed, ETA, and active cancellation on either peer.
- **SHA-256 Integrity Verification**: Streaming SHA-256 computed prior to sending and verified byte-for-byte on the receiver before committing `.part` temporary files.
- **Transfer History**: Local JSON persistence with search by filename/device/IP, filter by status, filter by date, detail viewer, and confirmed clear.
- **Settings**: Configurable device name, download folder, TCP/UDP ports, discovery toggle, auto-start server, concurrency limit, max file size/count, buffer size, and Light/Dark theme.

## 5. Technologies Used

- **Language**: Java 25+ (compiled with `--release 25`, verified on JDK 25.0.2)
- **GUI**: Java Swing & Java AWT / Java2D
- **Networking**: `java.net.Socket`, `java.net.ServerSocket`, `java.net.DatagramSocket`, `ExecutorService`
- **File I/O**: `java.nio.file.Files`, `BufferedInputStream`, `BufferedOutputStream`
- **Security & Integrity**: `java.security.MessageDigest` (SHA-256), `SecureRandom`, strict path normalization & traversal validation
- **Persistence**: Local JSON via Jackson (`jackson-databind`, `jackson-datatype-jsr310`)
- **Build & Testing**: Apache Maven, JUnit 5 (`junit-jupiter`)

## 6. Architecture Overview

DropLink uses a layered architecture separating UI, services, security, networking, models, and persistence. See [ARCHITECTURE.md](ARCHITECTURE.md) for the component diagram and design rationale.

## 7. Package Structure

```text
com.droplink
├── Main.java
├── config
│   ├── AppConfig.java
│   └── NetworkConfig.java
├── model
│   ├── ConflictResolution.java
│   ├── Device.java
│   ├── HistoryEntry.java
│   ├── Transfer.java
│   ├── TransferDirection.java
│   ├── TransferFile.java
│   ├── TransferRequest.java
│   └── TransferStatus.java
├── network
│   ├── ConnectionManager.java
│   ├── DeviceDiscoveryListener.java
│   ├── FileTransferClient.java
│   ├── FileTransferServer.java
│   ├── NetworkDiscovery.java
│   └── NetworkProtocol.java
├── security
│   ├── FileValidator.java
│   └── TransferValidator.java
├── service
│   ├── ChecksumService.java
│   ├── DeviceService.java
│   ├── FileService.java
│   ├── HistoryService.java
│   ├── SettingsService.java
│   └── TransferService.java
├── ui
│   ├── DashboardPanel.java
│   ├── DevicesPanel.java
│   ├── HistoryPanel.java
│   ├── IncomingTransferDialog.java
│   ├── MainFrame.java
│   ├── ReceivePanel.java
│   ├── SendPanel.java
│   ├── SettingsPanel.java
│   ├── ThemeManager.java
│   └── components
│       ├── DeviceCard.java
│       ├── IconFactory.java
│       ├── ModernButton.java
│       ├── ProgressPanel.java
│       ├── RoundedPanel.java
│       └── TransferCard.java
├── util
│   ├── FileUtils.java
│   ├── FormatUtils.java
│   ├── LoggerUtil.java
│   └── NetworkUtils.java
└── exception
    ├── NetworkException.java
    └── TransferException.java
```

## 8. How Networking Works

DropLink separates peer discovery (UDP) from file streaming (TCP). Each transfer runs on an independent socket and worker thread, bounded by configurable concurrency limits and socket timeouts (`CONNECT_TIMEOUT_MS = 8000`, `SOCKET_SO_TIMEOUT_MS = 30000`). See [NETWORK_PROTOCOL.md](NETWORK_PROTOCOL.md) for full packet/frame specifications.

## 9. How Device Discovery Works

When discovery is enabled, `NetworkDiscovery` broadcasts a minimal UDP announcement every 2.5 seconds across active IPv4 subnet broadcast addresses and `255.255.255.255` on UDP port `48556`. Peers that stop announcing for 10 seconds are pruned automatically. If a router or campus/corporate firewall blocks UDP broadcast, users can add or connect to any peer manually using its IP address and TCP port.

## 10. How File Transfer Works

1. The sender collects selected files and recursively traverses folders (rejecting escaping symlinks) without loading file contents into RAM.
2. `FileTransferClient` streams SHA-256 digests for the batch, opens a TCP socket to the receiver, and sends `MSG_TRANSFER_REQUEST`.
3. `FileTransferServer` validates metadata limits and path safety, then prompts the receiving user via `IncomingTransferDialog`.
4. Once accepted, files stream in configurable chunks (default 64 KB) into hidden `.part` temporary files on the receiver.
5. Either peer can cancel at any moment; cancelling closes the socket and deletes incomplete `.part` files.

## 11. How Checksum Verification Works

- Before transmission, `ChecksumService` computes each file's SHA-256 digest via buffered streaming.
- While receiving chunks, `FileTransferServer` updates a live `SHA-256` `MessageDigest`.
- At `MSG_FILE_END`, the receiver compares its computed digest against the sender's checksum using `MessageDigest.isEqual`.
- Only verified files are atomically moved (`Files.move`) into the destination folder. Mismatches delete the `.part` file, fail the transfer, and report the error.

## 12. Security Limitations

- **Unencrypted Transport (v1.0)**: Plain TCP sockets are used without TLS encryption. File contents and metadata are **not encrypted in transit**. Use DropLink only on trusted local networks.
- **Network Interface Exposure**: When the receiving server is active, it binds to local network interfaces on the configured TCP port (`48555` by default) so peers on the LAN can connect. Users can start/stop the receiving server at any time from the Dashboard, Receive, or Settings screens.
- **Implemented Protections**:
  - Explicit user approval required before accepting any transfer.
  - Strict destination path validation rejecting absolute paths, drive prefixes, backslashes, `..` traversal, reserved OS names, and escaping symlinks.
  - Configurable limits on file size, file count, and concurrent transfers.
  - No Java object deserialization (`ObjectInputStream`) on network streams.
  - Downloaded files are never executed or automatically opened.

## 13. System Requirements

- Java 25 or later (JDK 25+)
- Apache Maven 3.8+ (to build from source)
- Windows, macOS, or Linux desktop environment on the same LAN/Wi-Fi subnet

## 14. Maven Installation & Build Instructions

```bash
git clone <repository-url>
cd droplink
mvn clean package
```

This compiles the project, runs all JUnit 5 unit and integration tests, and builds the self-contained runnable shaded JAR at `target/droplink-1.0.0.jar` (all Jackson runtime dependencies are shaded inside).

## 15. How to Run the Application

### Using the packaged runnable JAR (recommended)

```bash
java -jar target/droplink-1.0.0.jar
```

### Using the launcher scripts

- **Windows**: `run-droplink.bat`
- **Linux / macOS**: `./run-droplink.sh` (make executable with `chmod +x run-droplink.sh`)

### Directly via Maven

```bash
mvn compile exec:java -Dexec.mainClass="com.droplink.Main"
```

## 16. How to Run Tests

```bash
mvn clean test
```

See [TESTING.md](TESTING.md) for the complete breakdown of unit and integration test coverage.

## 17. How to Connect Two Computers

1. Connect both computers to the same Wi-Fi network or Ethernet LAN.
2. Launch DropLink on both machines and ensure the **Receiving Server** is running on the recipient (green indicator in sidebar / Dashboard).
3. Allow TCP port `48555` (and UDP port `48556` for discovery) through the OS firewall if prompted.
4. On the sender, open **Nearby Devices** or **Send Files**:
   - Select the discovered peer from the dropdown, **or**
   - Type the recipient's local IP address (shown on the recipient's Dashboard) and port `48555` manually.
5. Add files or folders and click **Send Files**.
6. On the recipient, review the incoming request dialog and click **Accept & Receive**.

## 18. Troubleshooting

- **Peer does not appear in Nearby Devices**: Corporate/campus Wi-Fi or Windows Firewall may block UDP broadcasts on port `48556`. Use **Manual IP Connection** with the peer's IP shown on its Dashboard.
- **Connection refused / timed out**: Verify the recipient's receiving server is started (`Receiver ON`), confirm both devices are on the same subnet, and allow inbound TCP on port `48555` in Windows Defender Firewall / `ufw`.
- **Port already in use**: Change the Listening TCP Port or Discovery UDP Port in **Settings** and click **Save & Apply Settings**.

## 19. Future Enhancements

- TLS/SSL encrypted transport with peer certificate pinning or pairing PIN verification.
- Resume support for interrupted multi-gigabyte transfers.
- Drag-and-drop file/folder addition onto the Send Files panel.
- Bidirectional clipboard text snippet sharing.

## 20. Screenshots

### Dashboard
![DropLink Dashboard](docs/screenshots/dashboard.png)

### Send Files & Folders
![DropLink Send Files](docs/screenshots/send-files.png)

### Receive Files
![DropLink Receive Files](docs/screenshots/receive-files.png)

### Nearby Devices
![DropLink Nearby Devices](docs/screenshots/nearby-devices.png)

### Incoming Transfer Approval Dialog
![Incoming Transfer Approval Dialog](docs/screenshots/incoming-approval-dialog.png)

### Transfer History
![DropLink Transfer History](docs/screenshots/transfer-history.png)

### Settings
![DropLink Settings](docs/screenshots/settings.png)
