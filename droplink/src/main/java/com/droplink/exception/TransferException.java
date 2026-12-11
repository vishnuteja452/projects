package com.droplink.exception;

/**
 * Exception thrown when a file transfer operation fails due to validation,
 * I/O errors, checksum mismatch, or user cancellation.
 */
public class TransferException extends Exception {

    public TransferException(String message) {
        super(message);
    }

    public TransferException(String message, Throwable cause) {
        super(message, cause);
    }
}
