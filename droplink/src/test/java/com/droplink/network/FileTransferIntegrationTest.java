package com.droplink.network;

import com.droplink.config.AppConfig;
import com.droplink.exception.NetworkException;
import com.droplink.exception.TransferException;
import com.droplink.model.ConflictResolution;
import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferStatus;
import com.droplink.service.ChecksumService;
import com.droplink.service.FileService;
import com.droplink.util.FileUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileTransferIntegrationTest {

    @TempDir
    Path tempDir;

    private final ChecksumService checksumService = new ChecksumService();
    private final FileService fileService = new FileService(checksumService);
    private FileTransferServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    private AppConfig createConfig(Path downloadDir, int bufferBytes) {
        AppConfig cfg = new AppConfig();
        cfg.setDeviceName("Test-Receiver");
        cfg.setDownloadDirectory(downloadDir.toString());
        cfg.setBufferSizeBytes(bufferBytes);
        return cfg;
    }

    @Test
    void transfersSingleFileAndVerifiesSha256() throws Exception {
        Path recvDir = tempDir.resolve("recv-single");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 16384);

        AtomicReference<Transfer> serverTransferRef = new AtomicReference<>();
        CountDownLatch serverDone = new CountDownLatch(1);

        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                serverTransferRef::set, t -> {}, t -> serverDone.countDown(), () -> {}
        );
        server.start(0);
        int port = server.getBoundPort();
        assertTrue(server.isRunning());

        Path srcFile = tempDir.resolve("hello.txt");
        String content = "DropLink real TCP transfer payload with SHA-256 verification!";
        Files.writeString(srcFile, content, StandardCharsets.UTF_8);

        Transfer clientTransfer = executeClientTransfer(srcFile, port, config);
        assertTrue(serverDone.await(10, TimeUnit.SECONDS));

        assertEquals(TransferStatus.COMPLETED, clientTransfer.getStatus());
        assertEquals(TransferStatus.COMPLETED, serverTransferRef.get().getStatus());
        Path receivedFile = recvDir.resolve("hello.txt");
        assertTrue(Files.isRegularFile(receivedFile));
        assertEquals(content, Files.readString(receivedFile, StandardCharsets.UTF_8));
    }

    @Test
    void transfersMultipleFilesAndNestedFolders() throws Exception {
        Path recvDir = tempDir.resolve("recv-folder");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 32768);

        CountDownLatch serverDone = new CountDownLatch(1);
        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                t -> {}, t -> {}, t -> serverDone.countDown(), () -> {}
        );
        server.start(0);

        Path folder = tempDir.resolve("MyBundle");
        Path nested = folder.resolve("assets").resolve("icons");
        Files.createDirectories(nested);
        Files.writeString(folder.resolve("notes.txt"), "top-level note");
        Files.writeString(nested.resolve("logo.txt"), "nested icon data");
        Path extraFile = tempDir.resolve("extra.dat");
        Files.write(extraFile, new byte[]{1, 2, 3, 4, 5, 6});

        List<TransferFile> files = fileService.collectFiles(List.of(folder, extraFile));
        long total = files.stream().mapToLong(TransferFile::getSizeBytes).sum();
        Transfer tx = new Transfer(FileUtils.generateSecureId(), TransferDirection.SENT,
                "Test-Receiver", "127.0.0.1", server.getBoundPort(), files, total);

        new FileTransferClient(new ConnectionManager(), fileService, checksumService)
                .executeSend(tx, config, null);

        assertTrue(serverDone.await(10, TimeUnit.SECONDS));
        assertEquals(TransferStatus.COMPLETED, tx.getStatus());
        assertEquals("top-level note", Files.readString(recvDir.resolve("MyBundle/notes.txt")));
        assertEquals("nested icon data", Files.readString(recvDir.resolve("MyBundle/assets/icons/logo.txt")));
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5, 6}, Files.readAllBytes(recvDir.resolve("extra.dat")));
    }

    @Test
    void streamsLargeFileWithoutFullMemoryAllocation() throws Exception {
        Path recvDir = tempDir.resolve("recv-large");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 65536);

        CountDownLatch serverDone = new CountDownLatch(1);
        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                t -> {}, t -> {}, t -> serverDone.countDown(), () -> {}
        );
        server.start(0);

        Path largeSrc = tempDir.resolve("large-stream.bin");
        byte[] block = new byte[65536];
        new Random(42).nextBytes(block);
        try (OutputStream out = Files.newOutputStream(largeSrc)) {
            for (int i = 0; i < 320; i++) { // 20 MB
                out.write(block);
            }
        }

        Transfer tx = executeClientTransfer(largeSrc, server.getBoundPort(), config);
        assertTrue(serverDone.await(30, TimeUnit.SECONDS));

        assertEquals(TransferStatus.COMPLETED, tx.getStatus());
        Path received = recvDir.resolve("large-stream.bin");
        assertTrue(Files.isRegularFile(received));
        assertEquals(checksumService.computeSha256(largeSrc), checksumService.computeSha256(received));
    }

    @Test
    void handlesRejectedTransferCleanly() throws Exception {
        Path recvDir = tempDir.resolve("recv-reject");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 16384);

        CountDownLatch serverDone = new CountDownLatch(1);
        AtomicReference<Transfer> serverTransfer = new AtomicReference<>();
        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> FileTransferServer.ApprovalDecision.rejected(),
                serverTransfer::set, t -> {}, t -> serverDone.countDown(), () -> {}
        );
        server.start(0);

        Path src = tempDir.resolve("secret.txt");
        Files.writeString(src, "do not save");

        Transfer tx = executeClientTransfer(src, server.getBoundPort(), config);
        assertTrue(serverDone.await(10, TimeUnit.SECONDS));

        assertEquals(TransferStatus.REJECTED, tx.getStatus());
        assertEquals(TransferStatus.REJECTED, serverTransfer.get().getStatus());
        assertFalse(Files.exists(recvDir.resolve("secret.txt")));
    }

    @Test
    void handlesCancelledTransferAndRemovesTempFiles() throws Exception {
        Path recvDir = tempDir.resolve("recv-cancel");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 16384);

        CountDownLatch startedSending = new CountDownLatch(1);
        CountDownLatch serverDone = new CountDownLatch(1);
        AtomicReference<Transfer> serverTxRef = new AtomicReference<>();

        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                t -> {
                    serverTxRef.set(t);
                    startedSending.countDown();
                },
                t -> {},
                t -> serverDone.countDown(),
                () -> {}
        );
        server.start(0);

        Path bigFile = tempDir.resolve("cancel-me.bin");
        byte[] block = new byte[65536];
        try (OutputStream out = Files.newOutputStream(bigFile)) {
            for (int i = 0; i < 200; i++) {
                out.write(block);
            }
        }

        List<TransferFile> files = fileService.collectFiles(List.of(bigFile));
        Transfer clientTx = new Transfer(FileUtils.generateSecureId(), TransferDirection.SENT,
                "Test-Receiver", "127.0.0.1", server.getBoundPort(), files, Files.size(bigFile));

        Thread senderThread = new Thread(() -> new FileTransferClient(
                new ConnectionManager(), fileService, checksumService).executeSend(clientTx, config, null));
        senderThread.start();

        assertTrue(startedSending.await(10, TimeUnit.SECONDS));
        clientTx.requestCancel();
        senderThread.join(10000);
        assertTrue(serverDone.await(10, TimeUnit.SECONDS));

        assertEquals(TransferStatus.CANCELLED, clientTx.getStatus());
        assertFalse(Files.exists(recvDir.resolve("cancel-me.bin")));
        try (var stream = Files.list(recvDir)) {
            assertEquals(0, stream.count(), "No partial .part files should remain after cancellation");
        }
    }

    @Test
    void detectsCorruptedChecksumAndFailsTransfer() throws Exception {
        Path recvDir = tempDir.resolve("recv-corrupt");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 16384);

        CountDownLatch serverDone = new CountDownLatch(1);
        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                t -> {}, t -> {}, t -> serverDone.countDown(), () -> {}
        );
        server.start(0);

        Path src = tempDir.resolve("corrupt.txt");
        Files.writeString(src, "original content");

        // Custom FileService returning a tampered SHA-256 checksum to simulate corruption mismatch
        FileService tamperedFileService = new FileService(checksumService) {
            @Override
            public void populateChecksums(List<TransferFile> files, int bufferSize,
                                          java.util.function.BooleanSupplier cancelCheck) throws TransferException {
                super.populateChecksums(files, bufferSize, cancelCheck);
                files.get(0).setSha256Hex("f".repeat(64));
            }
        };

        List<TransferFile> files = tamperedFileService.collectFiles(List.of(src));
        Transfer tx = new Transfer(FileUtils.generateSecureId(), TransferDirection.SENT,
                "Test-Receiver", "127.0.0.1", server.getBoundPort(), files, Files.size(src));

        new FileTransferClient(new ConnectionManager(), tamperedFileService, checksumService)
                .executeSend(tx, config, null);

        assertTrue(serverDone.await(10, TimeUnit.SECONDS));
        assertEquals(TransferStatus.FAILED, tx.getStatus());
        assertFalse(Files.exists(recvDir.resolve("corrupt.txt")));
    }

    @Test
    void handlesInterruptedConnectionGracefully() throws Exception {
        Path recvDir = tempDir.resolve("recv-interrupt");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 16384);

        CountDownLatch serverAccepted = new CountDownLatch(1);
        AtomicReference<Transfer> serverTx = new AtomicReference<>();

        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                t -> {
                    serverTx.set(t);
                    serverAccepted.countDown();
                },
                t -> {},
                t -> {},
                () -> {}
        );
        server.start(0);

        Path src = tempDir.resolve("interrupt.bin");
        try (OutputStream out = Files.newOutputStream(src)) {
            byte[] block = new byte[65536];
            for (int i = 0; i < 160; i++) {
                out.write(block);
            }
        }

        List<TransferFile> files = fileService.collectFiles(List.of(src));
        Transfer tx = new Transfer(FileUtils.generateSecureId(), TransferDirection.SENT,
                "Test-Receiver", "127.0.0.1", server.getBoundPort(), files, Files.size(src));

        Thread senderThread = new Thread(() -> new FileTransferClient(
                new ConnectionManager(), fileService, checksumService).executeSend(tx, config, null));
        senderThread.start();

        assertTrue(serverAccepted.await(10, TimeUnit.SECONDS));
        // Abruptly close server-side channel to simulate network drop
        Transfer st = serverTx.get();
        while (st.getStatus() == TransferStatus.WAITING_FOR_APPROVAL) {
            Thread.sleep(10);
        }
        st.requestCancel();
        senderThread.join(10000);

        assertNotEquals(TransferStatus.COMPLETED, tx.getStatus());
        assertFalse(Files.exists(recvDir.resolve("interrupt.bin")));
    }

    @Test
    void supportsSimultaneousTransfersWithoutCorruption() throws Exception {
        Path recvDir = tempDir.resolve("recv-concurrent");
        Files.createDirectories(recvDir);
        AppConfig config = createConfig(recvDir, 32768);
        config.setMaxSimultaneousTransfers(4);

        CountDownLatch bothDone = new CountDownLatch(2);
        server = new FileTransferServer(
                () -> config, fileService, checksumService,
                (req, dest) -> new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME),
                t -> {}, t -> {}, t -> bothDone.countDown(), () -> {}
        );
        server.start(0);
        int port = server.getBoundPort();

        Path fileA = tempDir.resolve("stream-a.bin");
        Path fileB = tempDir.resolve("stream-b.bin");
        byte[] dataA = new byte[2 * 1024 * 1024];
        byte[] dataB = new byte[2 * 1024 * 1024];
        new Random(101).nextBytes(dataA);
        new Random(202).nextBytes(dataB);
        Files.write(fileA, dataA);
        Files.write(fileB, dataB);

        AtomicReference<Transfer> txA = new AtomicReference<>();
        AtomicReference<Transfer> txB = new AtomicReference<>();

        Thread t1 = new Thread(() -> {
            try {
                txA.set(executeClientTransfer(fileA, port, config));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        Thread t2 = new Thread(() -> {
            try {
                txB.set(executeClientTransfer(fileB, port, config));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        t1.start();
        t2.start();
        t1.join(20000);
        t2.join(20000);
        assertTrue(bothDone.await(20, TimeUnit.SECONDS));

        assertEquals(TransferStatus.COMPLETED, txA.get().getStatus());
        assertEquals(TransferStatus.COMPLETED, txB.get().getStatus());
        assertEquals(checksumService.computeSha256(fileA), checksumService.computeSha256(recvDir.resolve("stream-a.bin")));
        assertEquals(checksumService.computeSha256(fileB), checksumService.computeSha256(recvDir.resolve("stream-b.bin")));
    }

    private Transfer executeClientTransfer(Path srcFile, int port, AppConfig config)
            throws TransferException, IOException {
        List<TransferFile> files = fileService.collectFiles(List.of(srcFile));
        Transfer tx = new Transfer(
                FileUtils.generateSecureId(),
                TransferDirection.SENT,
                "Test-Receiver",
                "127.0.0.1",
                port,
                files,
                Files.size(srcFile)
        );
        new FileTransferClient(new ConnectionManager(), fileService, checksumService)
                .executeSend(tx, config, null);
        return tx;
    }
}
