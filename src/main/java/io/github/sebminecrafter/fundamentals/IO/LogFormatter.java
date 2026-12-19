package io.github.sebminecrafter.fundamentals.IO;

import java.util.logging.LogRecord;

import static io.github.sebminecrafter.fundamentals.Main.config;

/// A formatter for logging
class LogFormatter extends java.util.logging.Formatter {
    /// The default time format string
    private static final String DEFAULT_TIME_FORMAT = "MM/dd/yyyy HH:mm:ss";

    /// Creates the log formatter.
    LogFormatter() {
    }

    @Override
    public String format(LogRecord r) {
        return "[" + timestamp() + "] "
                + "[" + r.getLevel() + "] "
                + r.getMessage() + '\n';
    }

    /// Formats the current timestamp
    ///
    /// @return The formatted time as a {@link String}
    ///
    private static String timestamp() {
        return timestamp(config == null ? null : config.getString("log-time-format"));
    }

    /// Formats the current timestamp
    ///
    /// @param pattern The pattern to format the timestamp with
    /// @return The time in `pattern`, or in the default format if the pattern is
    ///         `null` or invalid.
    ///
    static String timestamp(String pattern) {
        try {
            if (pattern != null)
                return new Time(pattern).toString();
        } catch (IllegalArgumentException e) {
            // Invalid pattern, use the default
        }
        return new Time(DEFAULT_TIME_FORMAT).toString();
    }
}
