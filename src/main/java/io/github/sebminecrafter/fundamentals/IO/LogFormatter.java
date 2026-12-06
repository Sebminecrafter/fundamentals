package io.github.sebminecrafter.fundamentals.IO;

import java.util.logging.LogRecord;

import static io.github.sebminecrafter.fundamentals.Main.config;

class LogFormatter extends java.util.logging.Formatter {
    private static final String DEFAULT_TIME_FORMAT = "MM/dd/yyyy HH:mm:ss";

    @Override
    public String format(LogRecord r) {
        return "[" + timestamp() + "] "
                + "[" + r.getLevel() + "] "
                + r.getMessage() + '\n';
    }

    /** The time in the configured format. A missing or invalid format must not stop messages from being logged. */
    private static String timestamp() {
        return timestamp(config == null ? null : config.getString("log-time-format"));
    }

    /** The time in {@code pattern}, or in the default format if the pattern is {@code null} or invalid. */
    static String timestamp(String pattern) {
        try {
            if (pattern != null) return new Time(pattern).toString();
        } catch (IllegalArgumentException e) {
            // Invalid pattern, use the default
        }
        return new Time(DEFAULT_TIME_FORMAT).toString();
    }
}
