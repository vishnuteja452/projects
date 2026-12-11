package com.droplink.model;

/**
 * Lifecycle statuses for a file transfer.
 */
public enum TransferStatus {
    PENDING("Pending"),
    CONNECTING("Connecting"),
    WAITING_FOR_APPROVAL("Waiting for Approval"),
    TRANSFERRING("Transferring"),
    VERIFYING("Verifying"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
    REJECTED("Rejected");

    private final String displayName;

    TransferStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED || this == REJECTED;
    }

    public boolean isActive() {
        return !isTerminal();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
