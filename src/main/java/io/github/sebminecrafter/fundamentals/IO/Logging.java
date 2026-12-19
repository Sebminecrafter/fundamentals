package io.github.sebminecrafter.fundamentals.IO;

import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.logging.*;

/// Logging for Fundamentals
public class Logging {
    /// The log file is moved to Fundamentals.log.1 on startup when it is larger
    /// than this
    private static final long MAX_LOG_BYTES = 5L * 1024 * 1024;
    /// How many old log files (Fundamentals.log.1, .2, ...) are kept
    private static final int OLD_LOGS_TO_KEEP = 3;
    /// The main logger instance
    private final Logger logger;
    /// The secondary (file) logger instance
    private final Logger secondaryLogger;
    /// The {@link FileHandler} for `.secondaryLogger`
    private FileHandler fileHandler;

    /// Creates a new Logging instance
    ///
    /// @param plugin The main plugin instance
    ///
    public Logging(@NonNull JavaPlugin plugin) {
        logger = plugin.getLogger();
        secondaryLogger = Logger.getLogger("Fundamentals Logger");
        // This logger is only for the log file, the console already gets the message
        // from the plugin logger
        secondaryLogger.setUseParentHandlers(false);
        File logFile = new File(plugin.getDataFolder(), "Fundamentals.log");
        rotateIfLarge(logFile);
        try {
            if (logFile.createNewFile()) {
                log("Created log file.");
            }
        } catch (IOException e) {
            log(Level.SEVERE, "Failed to create log file.");
            log(Level.SEVERE, "Stack trace: " + Arrays.toString(e.getStackTrace()));
        }
        try {
            fileHandler = new FileHandler(logFile.getPath(), true);
            secondaryLogger.addHandler(fileHandler);
            fileHandler.setFormatter(new LogFormatter());
        } catch (SecurityException | IOException e) {
            logger.severe(Arrays.toString(e.getStackTrace()));
        }
    }

    /// Starts a new log file if the current one is large, so it doesn't grow
    /// forever.
    ///
    /// @param logFile The {@link File} to write
    ///
    private void rotateIfLarge(File logFile) {
        try {
            rotateIfLarge(logFile, MAX_LOG_BYTES, OLD_LOGS_TO_KEEP);
        } catch (IOException e) {
            log(Level.WARNING, "Failed to rotate the log file: " + e.getMessage());
        }
    }

    /// If `logFile` is at least `maxBytes`, renames it to `<name>.1`. The old log
    /// files are moved
    /// up one number first (.1 to .2, and so on), and the one that would pass
    /// `oldLogsToKeep` is deleted.
    ///
    /// @param logFile       The file to rotate
    /// @param maxBytes      The maximum size the file may reach
    /// @param oldLogsToKeep How many previous files to keep when rotating
    /// @return Whether the file was rotated
    /// @throws IOException if a log file cannot be deleted or moved
    ///
    static boolean rotateIfLarge(File logFile, long maxBytes, int oldLogsToKeep) throws IOException {
        if (!logFile.exists() || logFile.length() < maxBytes)
            return false;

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

    /// Gets a previous log file
    ///
    /// @param logFile The base file
    /// @param number  The previous log index
    /// @return The previous file
    ///
    private static File oldLog(File logFile, int number) {
        return new File(logFile.getParentFile(), logFile.getName() + "." + number);
    }

    /// Closes the {@link FileHandler} for `.secondaryLogger` (`.fileHandler`)
    public void closeFileHandler() {
        if (fileHandler != null) {
            fileHandler.close();
            if (secondaryLogger != null) {
                secondaryLogger.removeHandler(fileHandler);
            }
        }
    }

    /// Removes formatting codes (§c, §l, etc.) from a message
    ///
    /// @param message The message to strip
    /// @return The message, stripped of formatting
    ///
    static String stripColors(String message) {
        return message.replaceAll("(?i)§[0-9A-FK-ORX]", "");
    }

    /// Logs to both `.logger` and `.secondaryLogger`
    ///
    /// @param level   The {@link Level} to log (e.g. `Level.INFO`)
    /// @param message The message to log
    ///
    public void logBoth(Level level, String message) {
        message = stripColors(message);

        log(level, message);
        if (secondaryLogger != null && secondaryLogger.isLoggable(level)) {
            secondaryLogger.log(level, message);
        }
    }

    /// Logs info to both `.logger` and `.secondaryLogger`.
    /// This is the same as `logBoth(Level.INFO, message)`
    ///
    /// @param message The message to log
    ///
    public void logBoth(String message) {
        logBoth(Level.INFO, message);
    }

    /// Logs to `.logger`
    ///
    /// @param level   The {@link Level} to log at
    /// @param message The message to log
    ///
    public void log(Level level, String message) {
        message = stripColors(message);

        if (logger != null) {
            if (logger.isLoggable(level))
                logger.log(level, message);
        } else {
            System.out.println("[Fundamentals - " + level + "]: " + message);
        }
    }

    /// Logs info to `.logger`.
    /// This is the same as `log(Level.INFO, message)`
    ///
    /// @param message The message to log
    ///
    public void log(String message) {
        log(Level.INFO, message);
    }
}
