package com.droplink.exception;

/**
 * Exception thrown when a TCP or UDP networking operation fails.
 */
public class NetworkException extends Exception {

    public NetworkException(String message) {
        super(message);
    }

    public NetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
