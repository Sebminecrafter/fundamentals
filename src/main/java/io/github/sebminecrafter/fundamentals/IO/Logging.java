package io.github.sebminecrafter.fundamentals.IO;

import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.logging.*;

public class Logging {
    /** The log file is moved to Fundamentals.log.1 on startup when it is larger than this */
    private static final long MAX_LOG_BYTES = 5L * 1024 * 1024;
    /** How many old log files (Fundamentals.log.1, .2, ...) are kept */
    private static final int OLD_LOGS_TO_KEEP = 3;

    private final Logger logger;
    private final Logger secondaryLogger;
    private FileHandler fileHandler;

    public Logging(@NonNull JavaPlugin plugin) {
        logger = plugin.getLogger();
        secondaryLogger = Logger.getLogger("Fundamentals Logger");
        // This logger is only for the log file, the console already gets the message from the plugin logger
        secondaryLogger.setUseParentHandlers(false);
        File logFile = new File(plugin.getDataFolder(), "Fundamentals.log");
        rotateIfLarge(logFile);
        try {
            if (logFile.createNewFile()) {
                log("Created log file.");
            }
        } catch (IOException e) {
            log(Level.SEVERE, "Failed to create log file.");
            log(Level.SEVERE, "Stack trace: "+ Arrays.toString(e.getStackTrace()));
        }
        try {
            fileHandler = new FileHandler(logFile.getPath(), true);
            secondaryLogger.addHandler(fileHandler);
            fileHandler.setFormatter(new LogFormatter());
        } catch (SecurityException | IOException e) {
            logger.severe(Arrays.toString(e.getStackTrace()));
        }
    }

    /** Starts a new log file if the current one is large, so it doesn't grow forever. */
    private void rotateIfLarge(File logFile) {
        try {
            rotateIfLarge(logFile, MAX_LOG_BYTES, OLD_LOGS_TO_KEEP);
        } catch (IOException e) {
            log(Level.WARNING, "Failed to rotate the log file: " + e.getMessage());
        }
    }

    /**
     * If {@code logFile} is at least {@code maxBytes}, renames it to {@code <name>.1}. The old log files are moved
     * up one number first (.1 to .2, and so on), and the one that would pass {@code oldLogsToKeep} is deleted.
     *
     * @return whether the file was rotated
     */
    static boolean rotateIfLarge(File logFile, long maxBytes, int oldLogsToKeep) throws IOException {
        if (!logFile.exists() || logFile.length() < maxBytes) return false;

        Files.deleteIfExists(oldLog(logFile, oldLogsToKeep).toPath());
        for (int i = oldLogsToKeep - 1; i >= 1; i--) {
            File older = oldLog(logFile, i);
            if (older.exists()) {
                Files.move(older.toPath(), oldLog(logFile, i + 1).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.move(logFile.toPath(), oldLog(logFile, 1).toPath(), StandardCopyOption.REPLACE_EXISTING);
        return true;
    }

    private static File oldLog(File logFile, int number) {
        return new File(logFile.getParentFile(), logFile.getName() + "." + number);
    }

    public void closeFileHandler() {
        if (fileHandler != null) {
            fileHandler.close();
            if (secondaryLogger != null) {
                secondaryLogger.removeHandler(fileHandler);
            }
        }
    }

    /** Removes the formatting codes (§c, §l, ...) so the logs are plain text. */
    static String stripColors(String message) {
        return message.replaceAll("(?i)§[0-9A-FK-ORX]", "");
    }

    public void logBoth(Level level, String message) {
        message = stripColors(message);

        log(level, message);
        if (secondaryLogger != null && secondaryLogger.isLoggable(level)) {
            secondaryLogger.log(level, message);
        }
    }
    public void logBoth(String message) {
        logBoth(Level.INFO, message);
    }

    public void log(Level level, String message) {
        message = stripColors(message);

        if (logger != null) {
            if (logger.isLoggable(level)) logger.log(level, message);
        } else {
            System.out.println("[Fundamentals - " + level + "]: " + message);
        }
    }
    public void log(String message) {
        log(Level.INFO, message);
    }
}

