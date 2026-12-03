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
        try {
            String pattern = config == null ? null : config.getString("log-time-format");
            if (pattern != null) return new Time(pattern).toString();
        } catch (IllegalArgumentException e) {
            // Invalid pattern, use the default
        }
        return new Time(DEFAULT_TIME_FORMAT).toString();
    }
}
