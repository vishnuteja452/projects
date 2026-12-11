package com.droplink.util;

import com.droplink.config.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Centralized logging helper using java.util.logging with concise formatting.
 */
public final class LoggerUtil {

    private static final Logger ROOT_LOGGER = Logger.getLogger("com.droplink");
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static volatile boolean initialized = false;

    private LoggerUtil() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        ROOT_LOGGER.setUseParentHandlers(false);
        ROOT_LOGGER.setLevel(Level.INFO);

        Formatter formatter = new Formatter() {
            @Override
            public String format(LogRecord record) {
                String ts = TIME_FORMAT.format(Instant.ofEpochMilli(record.getMillis()));
                StringBuilder sb = new StringBuilder();
                sb.append('[').append(ts).append("] [")
                        .append(record.getLevel().getName()).append("] ")
                        .append(record.getLoggerName()).append(": ")
                        .append(formatMessage(record)).append(System.lineSeparator());
                if (record.getThrown() != null) {
                    sb.append("  Exception: ").append(record.getThrown().getClass().getSimpleName())
                            .append(" - ").append(record.getThrown().getMessage())
                            .append(System.lineSeparator());
                }
                return sb.toString();
            }
        };

        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(Level.INFO);
        console.setFormatter(formatter);
        ROOT_LOGGER.addHandler(console);

        try {
            Path logDir = AppConfig.resolveDefaultDataDirectory().resolve("logs");
            Files.createDirectories(logDir);
            FileHandler fileHandler = new FileHandler(logDir.resolve("droplink.log").toString(), 2 * 1024 * 1024, 3, true);
            fileHandler.setLevel(Level.INFO);
            fileHandler.setFormatter(formatter);
            ROOT_LOGGER.addHandler(fileHandler);
        } catch (IOException ignored) {
            // Console logging remains active if log directory cannot be created.
        }
        initialized = true;
    }

    public static Logger getLogger(Class<?> clazz) {
        init();
        return Logger.getLogger(clazz.getName());
    }
}
