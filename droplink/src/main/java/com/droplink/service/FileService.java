package com.droplink.service;

import com.droplink.exception.TransferException;
import com.droplink.model.ConflictResolution;
import com.droplink.model.TransferFile;
import com.droplink.security.FileValidator;
import com.droplink.util.FileUtils;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Handles file discovery for outgoing batches, folder traversal, and safe destination path resolution.
 */
public class FileService {

    private final ChecksumService checksumService;

    public FileService(ChecksumService checksumService) {
        this.checksumService = checksumService;
    }

    /**
     * Collects outgoing TransferFile descriptors for selected files and folders without reading contents into RAM.
     */
    public List<TransferFile> collectFiles(List<Path> selectedPaths) throws TransferException {
        if (selectedPaths == null || selectedPaths.isEmpty()) {
            throw new TransferException("Select at least one file or folder to send.");
        }

        List<TransferFile> result = new ArrayList<>();
        Set<String> usedRelativePaths = new HashSet<>();

        for (Path selected : selectedPaths) {
            if (selected == null || !Files.exists(selected)) {
                throw new TransferException("Selected path does not exist: " + selected);
            }
            if (!Files.isReadable(selected)) {
                throw new TransferException("Permission denied reading: " + selected.getFileName());
            }

            if (Files.isRegularFile(selected)) {
                addSingleFile(selected, selected.getFileName().toString(), result, usedRelativePaths);
            } else if (Files.isDirectory(selected)) {
                collectFolder(selected, result, usedRelativePaths);
            } else {
                throw new TransferException("Unsupported file type: " + selected.getFileName());
            }
        }

        if (result.isEmpty()) {
            throw new TransferException("No transferable regular files were found in the selection.");
        }
        return result;
    }

    private void addSingleFile(Path filePath, String relativePath,
                               List<TransferFile> result, Set<String> usedRelativePaths) throws TransferException {
        String normalizedRel = relativePath.replace('\\', '/');
        FileValidator.validateRelativePath(normalizedRel);
        if (!usedRelativePaths.add(normalizedRel)) {
            throw new TransferException("Duplicate file path in selection: " + normalizedRel);
        }
        try {
            long size = Files.size(filePath);
            TransferFile tf = new TransferFile(result.size(), normalizedRel,
                    filePath.getFileName().toString(), size, "");
            tf.setLocalSourcePath(filePath);
            result.add(tf);
        } catch (IOException e) {
            throw new TransferException("Cannot inspect file size: " + filePath.getFileName(), e);
        }
    }

    private void collectFolder(Path rootFolder, List<TransferFile> result,
                               Set<String> usedRelativePaths) throws TransferException {
        String rootName = rootFolder.getFileName() != null
                ? rootFolder.getFileName().toString()
                : "folder";

        try {
            // Do not follow symlinks outside the selected folder.
            Files.walkFileTree(rootFolder, EnumSet.noneOf(FileVisitOption.class), Integer.MAX_VALUE,
                    new SimpleFileVisitor<>() {
                        @Override
                        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                            if (!dir.equals(rootFolder) && Files.isSymbolicLink(dir)
                                    && !FileValidator.isSafeLocalEntry(rootFolder, dir)) {
                                return FileVisitResult.SKIP_SUBTREE;
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                                throws IOException {
                            if (Files.isSymbolicLink(file) && !FileValidator.isSafeLocalEntry(rootFolder, file)) {
                                return FileVisitResult.CONTINUE;
                            }
                            if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
                                return FileVisitResult.CONTINUE;
                            }
                            Path rel = rootFolder.relativize(file);
                            String relPath = rootName + "/" + rel.toString().replace('\\', '/');
                            try {
                                addSingleFile(file, relPath, result, usedRelativePaths);
                            } catch (TransferException ex) {
                                throw new IOException(ex.getMessage(), ex);
                            }
                            return FileVisitResult.CONTINUE;
                        }
                    });
        } catch (IOException e) {
            if (e.getCause() instanceof TransferException te) {
                throw te;
            }
            throw new TransferException("Failed to traverse folder: " + rootFolder.getFileName(), e);
        }
    }

    /**
     * Computes SHA-256 checksums for every file in the batch using streaming I/O.
     */
    public void populateChecksums(List<TransferFile> files, int bufferSize, BooleanSupplier cancelCheck)
            throws TransferException {
        for (TransferFile file : files) {
            if (cancelCheck != null && cancelCheck.getAsBoolean()) {
                throw new TransferException("Transfer cancelled before sending.");
            }
            Path source = file.getLocalSourcePath();
            if (source == null || !Files.isRegularFile(source)) {
                throw new TransferException("Source file is no longer available: " + file.getFileName());
            }
            String hash = checksumService.computeSha256(source, bufferSize, cancelCheck);
            file.setSha256Hex(hash);
        }
    }

    /**
     * Resolves a validated destination path and applies the selected conflict resolution policy.
     * Returns null when ConflictResolution.SKIP applies to an existing file.
     */
    public Path resolveDestinationWithConflict(Path destinationRoot, String relativePath,
                                             ConflictResolution resolution) throws TransferException {
        Path safeTarget = FileValidator.validateAndResolveDestination(destinationRoot, relativePath);
        if (!Files.exists(safeTarget)) {
            return safeTarget;
        }
        ConflictResolution policy = resolution != null ? resolution : ConflictResolution.AUTO_RENAME;
        return switch (policy) {
            case AUTO_RENAME -> FileUtils.resolveUniqueFilePath(safeTarget);
            case SKIP -> null;
            case CANCEL -> throw new TransferException(
                    "Destination file already exists: " + relativePath);
        };
    }
}
