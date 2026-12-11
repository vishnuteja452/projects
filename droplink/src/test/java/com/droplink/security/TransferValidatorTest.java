package com.droplink.security;

import com.droplink.config.AppConfig;
import com.droplink.config.NetworkConfig;
import com.droplink.exception.TransferException;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferValidatorTest {

    @TempDir
    Path tempDir;

    private static final String VALID_HASH = "a".repeat(64);

    @Test
    void acceptsValidTransferRequest() {
        TransferRequest req = new TransferRequest(
                "id-123", NetworkConfig.PROTOCOL_VERSION, "Peer-A", "192.168.1.20", 48555,
                List.of(new TransferFile(0, "folder/test.txt", "test.txt", 128, VALID_HASH)),
                128
        );
        AppConfig cfg = new AppConfig();
        assertDoesNotThrow(() -> TransferValidator.validateIncomingRequest(req, cfg, tempDir));
    }

    @Test
    void rejectsUnsupportedProtocolVersion() {
        TransferRequest req = new TransferRequest(
                "id-123", (short) 99, "Peer-A", "192.168.1.20", 48555,
                List.of(new TransferFile(0, "test.txt", "test.txt", 10, VALID_HASH)),
                10
        );
        assertThrows(TransferException.class,
                () -> TransferValidator.validateIncomingRequest(req, new AppConfig(), tempDir));
    }

    @Test
    void rejectsFileSizeAndCountLimits() {
        AppConfig cfg = new AppConfig();
        cfg.setMaxIncomingFileSizeBytes(100);
        cfg.setMaxIncomingFileCount(1);

        TransferRequest oversized = new TransferRequest(
                "id-1", NetworkConfig.PROTOCOL_VERSION, "Peer", "127.0.0.1", 48555,
                List.of(new TransferFile(0, "big.bin", "big.bin", 200, VALID_HASH)),
                200
        );
        assertThrows(TransferException.class,
                () -> TransferValidator.validateIncomingRequest(oversized, cfg, tempDir));

        TransferRequest tooMany = new TransferRequest(
                "id-2", NetworkConfig.PROTOCOL_VERSION, "Peer", "127.0.0.1", 48555,
                List.of(
                        new TransferFile(0, "a.txt", "a.txt", 10, VALID_HASH),
                        new TransferFile(1, "b.txt", "b.txt", 10, VALID_HASH)
                ),
                20
        );
        assertThrows(TransferException.class,
                () -> TransferValidator.validateIncomingRequest(tooMany, cfg, tempDir));
    }

    @Test
    void rejectsTotalSizeMismatchDuplicatesAndBadChecksums() {
        AppConfig cfg = new AppConfig();

        TransferRequest badTotal = new TransferRequest(
                "id-3", NetworkConfig.PROTOCOL_VERSION, "Peer", "127.0.0.1", 48555,
                List.of(new TransferFile(0, "a.txt", "a.txt", 10, VALID_HASH)),
                999
        );
        assertThrows(TransferException.class,
                () -> TransferValidator.validateIncomingRequest(badTotal, cfg, tempDir));

        TransferRequest dupes = new TransferRequest(
                "id-4", NetworkConfig.PROTOCOL_VERSION, "Peer", "127.0.0.1", 48555,
                List.of(
                        new TransferFile(0, "a.txt", "a.txt", 10, VALID_HASH),
                        new TransferFile(1, "a.txt", "a.txt", 10, VALID_HASH)
                ),
                20
        );
        assertThrows(TransferException.class,
                () -> TransferValidator.validateIncomingRequest(dupes, cfg, tempDir));

        TransferRequest badHash = new TransferRequest(
                "id-5", NetworkConfig.PROTOCOL_VERSION, "Peer", "127.0.0.1", 48555,
                List.of(new TransferFile(0, "a.txt", "a.txt", 10, "not-a-sha256")),
                10
        );
        assertThrows(TransferException.class,
                () -> TransferValidator.validateIncomingRequest(badHash, cfg, tempDir));
    }
}
