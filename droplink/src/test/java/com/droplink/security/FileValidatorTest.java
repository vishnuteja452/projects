package com.droplink.security;

import com.droplink.exception.TransferException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileValidatorTest {

    @TempDir
    Path tempDir;

    @Test
    void acceptsValidRelativePathsInsideDestination() throws TransferException {
        Path resolved = FileValidator.validateAndResolveDestination(tempDir, "docs/2026/report.pdf");
        assertTrue(resolved.startsWith(tempDir.toAbsolutePath().normalize()));
        assertEquals(tempDir.resolve("docs").resolve("2026").resolve("report.pdf").normalize(), resolved);
    }

    @Test
    void rejectsDirectoryTraversalSegments() {
        assertThrows(TransferException.class,
                () -> FileValidator.validateAndResolveDestination(tempDir, "../outside.txt"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateAndResolveDestination(tempDir, "sub/../../outside.txt"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateAndResolveDestination(tempDir, "./file.txt"));
    }

    @Test
    void rejectsAbsoluteAndDriveQualifiedPaths() {
        assertThrows(TransferException.class,
                () -> FileValidator.validateAndResolveDestination(tempDir, "/etc/passwd"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateAndResolveDestination(tempDir, "C:/Windows/System32/cmd.exe"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateAndResolveDestination(tempDir, "sub\\file.txt"));
    }

    @Test
    void rejectsReservedNamesNullBytesAndIllegalCharacters() {
        assertThrows(TransferException.class,
                () -> FileValidator.validateRelativePath("CON.txt"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateRelativePath("folder/NUL"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateRelativePath("bad\0name.txt"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateRelativePath("file<name>.txt"));
        assertThrows(TransferException.class,
                () -> FileValidator.validateRelativePath("trailing."));
    }
}
