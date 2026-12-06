package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingTest {
    private static File write(Path dir, String name, String content) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, content);
        return file.toFile();
    }

    private static String read(Path dir, String name) throws IOException {
        return Files.readString(dir.resolve(name));
    }

    // Log rotation

    @Test
    void doesNotRotateAMissingFile(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: does not rotate a missing file");
        File log = dir.resolve("Fundamentals.log").toFile();

        assertFalse(Logging.rotateIfLarge(log, 10, 3));
        assertFalse(Files.exists(dir.resolve("Fundamentals.log.1")));
    }

    @Test
    void doesNotRotateASmallFile(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: does not rotate a small file");
        File log = write(dir, "Fundamentals.log", "123456789");

        assertFalse(Logging.rotateIfLarge(log, 10, 3));
        assertEquals("123456789", read(dir, "Fundamentals.log"));
        assertFalse(Files.exists(dir.resolve("Fundamentals.log.1")));
    }

    @Test
    void rotatesAFileThatReachedTheLimit(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: rotates a file that reached the limit");
        File log = write(dir, "Fundamentals.log", "0123456789");

        assertTrue(Logging.rotateIfLarge(log, 10, 3));
        assertFalse(Files.exists(dir.resolve("Fundamentals.log")));
        assertEquals("0123456789", read(dir, "Fundamentals.log.1"));
    }

    @Test
    void movesTheOlderLogsUp(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: moves the older logs up");
        File log = write(dir, "Fundamentals.log", "new");
        write(dir, "Fundamentals.log.1", "one");
        write(dir, "Fundamentals.log.2", "two");

        assertTrue(Logging.rotateIfLarge(log, 1, 3));
        assertEquals("new", read(dir, "Fundamentals.log.1"));
        assertEquals("one", read(dir, "Fundamentals.log.2"));
        assertEquals("two", read(dir, "Fundamentals.log.3"));
    }

    @Test
    void deletesTheOldestLogBeyondTheLimit(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: deletes the oldest log beyond the limit");
        File log = write(dir, "Fundamentals.log", "new");
        write(dir, "Fundamentals.log.1", "one");
        write(dir, "Fundamentals.log.2", "two");
        write(dir, "Fundamentals.log.3", "three");

        assertTrue(Logging.rotateIfLarge(log, 1, 3));
        assertEquals("two", read(dir, "Fundamentals.log.3"));
        assertFalse(Files.exists(dir.resolve("Fundamentals.log.4")));
    }

    @Test
    void canKeepASingleOldLog(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: can keep a single old log");
        File log = write(dir, "Fundamentals.log", "new");
        write(dir, "Fundamentals.log.1", "one");

        assertTrue(Logging.rotateIfLarge(log, 1, 1));
        assertEquals("new", read(dir, "Fundamentals.log.1"));
        assertFalse(Files.exists(dir.resolve("Fundamentals.log.2")));
    }

    @Test
    void rotatesWhenSomeOldLogsAreMissing(@TempDir Path dir) throws IOException {
        TestLog.log("Logging: rotates when some old logs are missing");
        File log = write(dir, "Fundamentals.log", "new");
        write(dir, "Fundamentals.log.2", "two");

        assertTrue(Logging.rotateIfLarge(log, 1, 3));
        assertEquals("new", read(dir, "Fundamentals.log.1"));
        assertEquals("two", read(dir, "Fundamentals.log.3"));
    }

    // Plain text logs

    @Test
    void removesFormattingCodes() {
        TestLog.log("Logging: removes formatting codes");
        assertEquals("Green bold plain", Logging.stripColors("§aGreen §lbold§r plain"));
        assertEquals("loud", Logging.stripColors("§A§Lloud"));
    }

    @Test
    void removesHexColors() {
        TestLog.log("Logging: removes hex colors");
        assertEquals("Red", Logging.stripColors("§x§f§f§0§0§0§0Red"));
    }

    @Test
    void leavesOtherTextAlone() {
        TestLog.log("Logging: leaves other text alone");
        assertEquals("plain text", Logging.stripColors("plain text"));
        assertEquals("&aampersand codes", Logging.stripColors("&aampersand codes"));
        assertEquals("§zoom", Logging.stripColors("§zoom"));
        assertEquals("", Logging.stripColors(""));
    }
}
