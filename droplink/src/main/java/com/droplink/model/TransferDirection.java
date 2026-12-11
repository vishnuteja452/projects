package com.droplink.model;

/**
 * Direction of a transfer relative to the local DropLink instance.
 */
public enum TransferDirection {
    SENT("Sent"),
    RECEIVED("Received");

    private final String displayName;

    TransferDirection(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
