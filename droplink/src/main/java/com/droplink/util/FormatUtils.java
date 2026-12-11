package com.droplink.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatting helpers for sizes, transfer speeds, durations, and timestamps.
 */
public final class FormatUtils {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private FormatUtils() {
    }

    public static String formatBytes(long bytes) {
        if (bytes < 0) {
            return "0 B";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        exp = Math.min(exp, units.length - 1);
        double value = bytes / Math.pow(1024, exp);
        return String.format(Locale.US, "%.2f %s", value, units[exp]);
    }

    public static String formatSpeed(double bytesPerSec) {
        if (bytesPerSec <= 0) {
            return "0 B/s";
        }
        return formatBytes((long) bytesPerSec) + "/s";
    }

    public static String formatEta(long seconds) {
        if (seconds < 0) {
            return "Calculating...";
        }
        if (seconds == 0) {
            return "0s";
        }
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes, secs);
        }
        if (minutes > 0) {
            return String.format("%dm %ds", minutes, secs);
        }
        return secs + "s";
    }

    public static String formatDurationMillis(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        }
        return formatEta(millis / 1000);
    }

    public static String formatTimestamp(Instant instant) {
        if (instant == null) {
            return "-";
        }
        return DATE_TIME_FORMATTER.format(instant);
    }
}
