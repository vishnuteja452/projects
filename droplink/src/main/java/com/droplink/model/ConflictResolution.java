package com.droplink.model;

/**
 * Strategy for handling destination file name collisions on the receiver.
 */
public enum ConflictResolution {
    AUTO_RENAME("Rename automatically"),
    SKIP("Skip existing files"),
    CANCEL("Cancel transfer on conflict");

    private final String displayName;

    ConflictResolution(String displayName) {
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
