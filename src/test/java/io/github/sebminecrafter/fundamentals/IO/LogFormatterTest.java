package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.Test;

import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LogFormatterTest {
    private static final String DEFAULT_FORMAT = "\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}";

    private static void assertMatches(String regex, String actual) {
        assertTrue(actual.matches(regex), "'" + actual + "' doesn't match " + regex);
    }

    @Test
    void usesTheConfiguredFormat() {
        TestLog.log("LogFormatter: uses the configured format");
        assertMatches("time:\\d{4}", LogFormatter.timestamp("'time:'yyyy"));
    }

    @Test
    void usesTheDefaultFormatWithoutAFormat() {
        TestLog.log("LogFormatter: uses the default format without a format");
        assertMatches(DEFAULT_FORMAT, LogFormatter.timestamp(null));
    }

    @Test
    void usesTheDefaultFormatForAnInvalidFormat() {
        TestLog.log("LogFormatter: uses the default format for an invalid format");
        assertMatches(DEFAULT_FORMAT, LogFormatter.timestamp("bbbbbb"));
        assertMatches(DEFAULT_FORMAT, LogFormatter.timestamp("'never closed"));
    }

    @Test
    void formatsALogRecord() {
        TestLog.log("LogFormatter: formats a log record");
        // There is no config in the tests, so this is also the default format
        String line = new LogFormatter().format(new LogRecord(Level.WARNING, "hello"));
        assertMatches("\\[" + DEFAULT_FORMAT + "] \\[WARNING] hello\n", line);
    }
}
