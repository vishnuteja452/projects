package com.droplink.service;

import com.droplink.exception.TransferException;
import com.droplink.model.ConflictResolution;
import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileServiceAndModelTest {

    @TempDir
    Path tempDir;

    private final ChecksumService checksumService = new ChecksumService();
    private final FileService fileService = new FileService(checksumService);

    @Test
    void handlesFilenameConflictsSafely() throws IOException, TransferException {
        Path existing = tempDir.resolve("photo.png");
        Files.writeString(existing, "existing");

        Path renamed = fileService.resolveDestinationWithConflict(tempDir, "photo.png", ConflictResolution.AUTO_RENAME);
        assertEquals("photo (1).png", renamed.getFileName().toString());

        Files.writeString(renamed, "existing2");
        Path renamed2 = fileService.resolveDestinationWithConflict(tempDir, "photo.png", ConflictResolution.AUTO_RENAME);
        assertEquals("photo (2).png", renamed2.getFileName().toString());

        Path skipped = fileService.resolveDestinationWithConflict(tempDir, "photo.png", ConflictResolution.SKIP);
        assertNull(skipped);

        assertThrows(TransferException.class,
                () -> fileService.resolveDestinationWithConflict(tempDir, "photo.png", ConflictResolution.CANCEL));
    }

    @Test
    void collectsFolderStructureRecursively() throws IOException, TransferException {
        Path root = tempDir.resolve("Project");
        Path sub = root.resolve("src").resolve("main");
        Files.createDirectories(sub);
        Files.writeString(root.resolve("readme.txt"), "hi");
        Files.writeString(sub.resolve("App.java"), "class App {}");

        List<TransferFile> collected = fileService.collectFiles(List.of(root));
        assertEquals(2, collected.size());
        assertTrue(collected.stream().anyMatch(f -> f.getRelativePath().equals("Project/readme.txt")));
        assertTrue(collected.stream().anyMatch(f -> f.getRelativePath().equals("Project/src/main/App.java")));
    }

    @Test
    void tracksTransferStatusTransitionsAndProgress() {
        TransferFile tf = new TransferFile(0, "data.bin", "data.bin", 1000, "a".repeat(64));
        Transfer transfer = new Transfer("id-1", TransferDirection.SENT, "Peer", "127.0.0.1", 48555,
                List.of(tf), 1000);

        assertEquals(TransferStatus.PENDING, transfer.getStatus());
        assertTrue(transfer.getStatus().isActive());
        assertEquals(0, transfer.getProgressPercent());

        transfer.setStatus(TransferStatus.CONNECTING);
        transfer.setStatus(TransferStatus.WAITING_FOR_APPROVAL);
        transfer.setStatus(TransferStatus.TRANSFERRING);
        transfer.addTransferredBytes(500);
        assertEquals(50, transfer.getProgressPercent());

        transfer.setStatus(TransferStatus.VERIFYING);
        transfer.addTransferredBytes(500);
        transfer.setStatus(TransferStatus.COMPLETED);
        assertEquals(100, transfer.getProgressPercent());
        assertFalse(transfer.getStatus().isActive());
        assertTrue(transfer.getStatus().isTerminal());
    }
}
