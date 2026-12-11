# DropLink Network Protocol Specification (v1)

DropLink uses two local-network transports:
1. **UDP Discovery (`NetworkDiscovery`)** — lightweight peer presence announcements.
2. **TCP File Transfer (`NetworkProtocol`)** — reliable stream-oriented file transfers with metadata validation and SHA-256 integrity checks.

---

## 1. UDP Discovery Protocol

- **Default Port**: `48556` (configurable)
- **Broadcast Interval**: `2500 ms`
- **Stale Device Timeout**: `10000 ms`
- **Targets**: All active IPv4 interface broadcast addresses plus `255.255.255.255`

### Datagram Payload Format (UTF-8)

```
DROPLINK_DISCOVERY|<protocolVersion>|<instanceId>|<deviceName>|<tcpPort>
```

Example:
```
DROPLINK_DISCOVERY|1|a4f8c019e22b4d01|Workstation-01|48555
```

- `instanceId`: 16-char `SecureRandom` hex identifier generated per app launch to filter self-broadcasts and avoid duplicate entries across multi-homed adapters.
- Only minimal metadata is broadcast; no filesystem paths, usernames, or transfer data are advertised.
- When networks block UDP broadcast/multicast, users can add peers manually by IP address and port.

---

## 2. TCP File Transfer Protocol

- **Default Port**: `48555` (configurable)
- **Magic Header**: 4 ASCII bytes `DRPL` (`0x44, 0x52, 0x50, 0x4C`)
- **Protocol Version**: 2-byte signed `short` (`1`)
- **String Encoding**: `int byteLength` (strictly bounded) + UTF-8 bytes

### Frame Types

| Byte | Name | Direction | Purpose |
|------|------|-----------|---------|
| `0x01` | `MSG_TRANSFER_REQUEST` | Client -> Server | Transfer batch metadata and per-file SHA-256 checksums |
| `0x02` | `MSG_TRANSFER_RESPONSE` | Server -> Client | Acceptance (`0x01`) or explicit rejection/error code |
| `0x03` | `MSG_FILE_HEADER` | Client -> Server | Signals start of file `fileIndex` and expected `fileSize` |
| `0x04` | `MSG_FILE_CHUNK` | Client -> Server | Streams raw file bytes (`int chunkLen` + `byte[chunkLen]`) |
| `0x05` | `MSG_FILE_END` | Client -> Server | Marks EOF and confirms `sha256Hex` |
| `0x06` | `MSG_FILE_ACK` | Server -> Client | Per-file SHA-256 verification ack (`ACK_OK`, `ACK_SKIPPED`, `ACK_ERROR`) |
| `0x07` | `MSG_CANCEL` | Bidirectional | Graceful cancellation notice before closing socket |
| `0x08` | `MSG_TRANSFER_COMPLETE` | Server -> Client | Batch completion confirmation |
| `0x09` | `MSG_ERROR` | Server -> Client | Error diagnostic |

### Response Codes (`MSG_TRANSFER_RESPONSE`)

- `0x01` `RESP_ACCEPTED`
- `0x02` `RESP_REJECTED_BY_USER`
- `0x03` `RESP_REJECTED_INVALID_METADATA`
- `0x04` `RESP_REJECTED_LIMIT_EXCEEDED`
- `0x05` `RESP_REJECTED_BUSY`
- `0x06` `RESP_UNSUPPORTED_VERSION`
- `0x07` `RESP_ERROR`

### Transfer Sequence

```
Client                                          Server
  |--- Magic("DRPL") + Version(1) -------------->|
  |--- MSG_TRANSFER_REQUEST (files + SHA-256) -->|
  |                                              |-- Validate limits, paths, disk space
  |                                              |-- Prompt user for explicit approval
  |<-- MSG_TRANSFER_RESPONSE (RESP_ACCEPTED) ----|
  |                                              |
  |  [For each file in batch]                    |
  |--- MSG_FILE_HEADER (index, size) ----------->|
  |--- MSG_FILE_CHUNK (chunkLen, bytes) -------->|  (streams to .part file + SHA-256)
  |--- ...                                       |
  |--- MSG_FILE_END (index, sha256Hex) --------->|  (compares SHA-256, moves .part -> target)
  |<-- MSG_FILE_ACK (ACK_OK / ACK_SKIPPED) ------|
  |                                              |
  |<-- MSG_TRANSFER_COMPLETE (success=true) -----|
```

### Security Notice

Plain TCP connections in DropLink v1.0 are **not encrypted**. DropLink is designed for trusted local networks and communicates this clearly in the UI.
