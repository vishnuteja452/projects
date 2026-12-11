# DropLink Testing Guide

DropLink uses **JUnit 5** (`junit-jupiter`) for automated unit and integration testing. All file-system tests operate inside JUnit `@TempDir` sandboxes so real user files and `~/.droplink` state are never touched.

## Running the Test Suite

From the project root:

```bash
mvn clean test
```

If using a specific JDK on Windows where `PATH` defaults to an older shim:

```powershell
$env:JAVA_HOME = "C:\Path\To\jdk-25"
mvn clean test
```

## Test Coverage

### Unit Tests

1. **`FileValidatorTest`** (`src/test/java/com/droplink/security/FileValidatorTest.java`)
   - Accepts valid normalized relative paths inside destination root.
   - Blocks directory traversal (`../`, `sub/../../`, `./`).
   - Rejects absolute Unix/Windows paths, drive letters (`C:`), and backslashes.
   - Rejects Windows reserved filenames (`CON`, `NUL`), null bytes, trailing dots, and illegal characters.

2. **`TransferValidatorTest`** (`src/test/java/com/droplink/security/TransferValidatorTest.java`)
   - Validates protocol version checks.
   - Enforces max file size and max file count limits.
   - Rejects total size mismatches, duplicate paths, and malformed SHA-256 strings.

3. **`ChecksumServiceTest`** (`src/test/java/com/droplink/service/ChecksumServiceTest.java`)
   - Verifies SHA-256 computation against standard test vectors (`"abc"`).
   - Streams a 24 MB binary file through 16 KB and 64 KB buffers without loading it into RAM.
   - Verifies cancellation support during checksum computation.

4. **`FileServiceAndModelTest`** (`src/test/java/com/droplink/service/FileServiceAndModelTest.java`)
   - Verifies conflict resolution (`AUTO_RENAME`, `SKIP`, `CANCEL`).
   - Verifies recursive folder collection preserving relative paths.
   - Verifies `Transfer` status transitions and percentage calculation.

5. **`SettingsAndHistoryPersistenceTest`** (`src/test/java/com/droplink/service/SettingsAndHistoryPersistenceTest.java`)
   - Verifies JSON save/reload for `SettingsService` and validation rejections (invalid ports, colliding TCP/UDP ports).
   - Verifies JSON save/reload, search, status/date filtering, and clearing in `HistoryService`.

6. **`NetworkDiscoveryTest`** (`src/test/java/com/droplink/network/NetworkDiscoveryTest.java`)
   - Verifies UDP announcement parsing and malformed packet rejection.
   - Verifies stale discovered device pruning while preserving manual device entries.

### Integration Tests

7. **`FileTransferIntegrationTest`** (`src/test/java/com/droplink/network/FileTransferIntegrationTest.java`)
   - Server startup/shutdown and ephemeral port binding.
   - Real localhost TCP single-file transfer with SHA-256 verification.
   - Multi-file + nested folder transfer preserving directory hierarchy.
   - Large-file (20 MB) buffered streaming transfer without full RAM allocation.
   - Explicit user rejection (`TransferStatus.REJECTED`).
   - Mid-transfer cancellation (`TransferStatus.CANCELLED`) verifying zero leftover `.part` files.
   - SHA-256 mismatch detection (`TransferStatus.FAILED`) ensuring corrupted files are discarded.
   - Interrupted connection handling.
   - Concurrent/simultaneous client transfers without data corruption.

8. **`TransferServiceIntegrationTest`** (`src/test/java/com/droplink/service/TransferServiceIntegrationTest.java`)
   - Full `TransferService` sender-to-receiver flow including automatic history persistence on both peers.
