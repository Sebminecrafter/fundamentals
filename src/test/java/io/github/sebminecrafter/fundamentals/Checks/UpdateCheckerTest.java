package io.github.sebminecrafter.fundamentals.Checks;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateCheckerTest {
    private static JsonArray array(String json) {
        return JsonParser.parseString(json).getAsJsonArray();
    }

    private static JsonObject object(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    // Server version

    @Test
    void readsTheMinecraftVersionFromTheBukkitVersion() {
        TestLog.log("UpdateChecker: reads the Minecraft version from the Bukkit version");
        assertEquals("1.21.3", UpdateChecker.serverVersionFrom("1.21.3-R0.1-SNAPSHOT"));
        assertEquals("1.21", UpdateChecker.serverVersionFrom("1.21-R0.1-SNAPSHOT"));
        assertEquals("1.21.8", UpdateChecker.serverVersionFrom("1.21.8.build.31-R0.1-SNAPSHOT"));
    }

    // Minecraft version order

    @Test
    void comparesMinecraftVersionsByNumber() {
        TestLog.log("UpdateChecker: compares Minecraft versions by number");
        assertTrue(UpdateChecker.compareVersion("1.20", "1.21") < 0);
        assertTrue(UpdateChecker.compareVersion("1.21.4", "1.21.3") > 0);
        assertEquals(0, UpdateChecker.compareVersion("1.21.3", "1.21.3"));
        // 1.9 is older than 1.10 (not a comparison of text)
        assertTrue(UpdateChecker.compareVersion("1.9", "1.10") < 0);
    }

    @Test
    void aMissingPatchNumberIsZero() {
        TestLog.log("UpdateChecker: a missing patch number is zero");
        assertEquals(0, UpdateChecker.compareVersion("1.21", "1.21.0"));
        assertTrue(UpdateChecker.compareVersion("1.21", "1.21.1") < 0);
    }

    @Test
    void preReleasesComeBeforeReleaseCandidatesBeforeTheRelease() {
        TestLog.log("UpdateChecker: pre-releases come before release candidates, before the release");
        assertTrue(UpdateChecker.compareVersion("1.21.3", "1.21.4-pre1") < 0);
        assertTrue(UpdateChecker.compareVersion("1.21.4-pre1", "1.21.4-pre2") < 0);
        assertTrue(UpdateChecker.compareVersion("1.21.4-pre2", "1.21.4-rc1") < 0);
        assertTrue(UpdateChecker.compareVersion("1.21.4-rc1", "1.21.4") < 0);
    }

    @Test
    void snapshotsAreOrderedByYearWeekAndLetter() {
        TestLog.log("UpdateChecker: snapshots are ordered by year, week and letter");
        assertTrue(UpdateChecker.compareVersion("24w14a", "24w14b") < 0);
        assertTrue(UpdateChecker.compareVersion("24w14b", "24w15a") < 0);
        assertTrue(UpdateChecker.compareVersion("23w51b", "24w01a") < 0);
        assertEquals(0, UpdateChecker.compareVersion("24W14A", "24w14a"));
    }

    // Plugin version order

    @Test
    void comparesPluginVersionsByNumber() {
        TestLog.log("UpdateChecker: compares plugin versions by number");
        assertTrue(UpdateChecker.isNewerPluginVersion("1.0.1", "1.0.0"));
        assertFalse(UpdateChecker.isNewerPluginVersion("1.0.0", "1.0.1"));
        assertFalse(UpdateChecker.isNewerPluginVersion("1.0.0", "1.0.0"));
        assertTrue(UpdateChecker.isNewerPluginVersion("1.10.0", "1.9.9"));
        assertTrue(UpdateChecker.isNewerPluginVersion("2.0.0", "1.99.99"));
    }

    @Test
    void aSnapshotIsOlderThanItsRelease() {
        TestLog.log("UpdateChecker: a snapshot is older than its release");
        assertTrue(UpdateChecker.isNewerPluginVersion("1.0.0", "1.0.0-SNAPSHOT"));
        assertFalse(UpdateChecker.isNewerPluginVersion("1.0.0-SNAPSHOT", "1.0.0"));
        assertFalse(UpdateChecker.isNewerPluginVersion("1.0.0-SNAPSHOT", "1.0.0-SNAPSHOT"));
        // But a snapshot of a later version is still newer
        assertTrue(UpdateChecker.isNewerPluginVersion("1.0.1-SNAPSHOT", "1.0.0"));
    }

    @Test
    void rejectsInvalidPluginVersions() {
        TestLog.log("UpdateChecker: rejects invalid plugin versions");
        assertThrows(IllegalArgumentException.class, () -> UpdateChecker.isNewerPluginVersion("1.0", "1.0.0"));
        assertThrows(IllegalArgumentException.class, () -> UpdateChecker.isNewerPluginVersion("1.0.0", "banana"));
        assertThrows(IllegalArgumentException.class, () -> UpdateChecker.isNewerPluginVersion("1.0.0-beta", "1.0.0"));
    }

    // Supported server versions

    @Test
    void aVersionSupportsServersAtOrAfterItsGameVersions() {
        TestLog.log("UpdateChecker: a version supports servers at or after its game versions");
        assertTrue(UpdateChecker.supportsServer(array("[\"1.20\", \"1.21\"]"), "1.21.3"));
        assertTrue(UpdateChecker.supportsServer(array("[\"1.21.3\"]"), "1.21.3"));
        assertFalse(UpdateChecker.supportsServer(array("[\"1.22\"]"), "1.21.3"));
    }

    @Test
    void noGameVersionsMeansNoSupport() {
        TestLog.log("UpdateChecker: no game versions means no support");
        assertFalse(UpdateChecker.supportsServer(null, "1.21.3"));
        assertFalse(UpdateChecker.supportsServer(array("[]"), "1.21.3"));
    }

    @Test
    void ignoresGameVersionsThatAreNotMinecraftVersions() {
        TestLog.log("UpdateChecker: ignores game versions that are not Minecraft versions");
        assertTrue(UpdateChecker.supportsServer(array("[\"not-a-version\", \"1.21\"]"), "1.21.3"));
        assertFalse(UpdateChecker.supportsServer(array("[\"not-a-version\"]"), "1.21.3"));
    }

    // Choosing the version to update to

    private static final String VERSIONS = """
            [
              {"version_number": "1.0.0", "game_versions": ["1.21"]},
              {"version_number": "1.2.0", "game_versions": ["1.21"]},
              {"version_number": "1.1.0", "game_versions": ["1.21"]}
            ]""";

    @Test
    void picksTheNewestCompatibleVersion() {
        TestLog.log("UpdateChecker: picks the newest compatible version");
        JsonObject latest = UpdateChecker.findLatestCompatible(array(VERSIONS), "1.21.3");
        assertEquals("1.2.0", latest.get("version_number").getAsString());
    }

    @Test
    void theOrderOfTheVersionListDoesNotMatter() {
        TestLog.log("UpdateChecker: the order of the version list does not matter");
        JsonArray reversed = array("""
                [
                  {"version_number": "1.1.0", "game_versions": ["1.21"]},
                  {"version_number": "1.2.0", "game_versions": ["1.21"]},
                  {"version_number": "1.0.0", "game_versions": ["1.21"]}
                ]""");
        assertEquals("1.2.0", UpdateChecker.findLatestCompatible(reversed, "1.21.3").get("version_number").getAsString());
    }

    @Test
    void skipsVersionsForNewerServers() {
        TestLog.log("UpdateChecker: skips versions for newer servers");
        JsonArray versions = array("""
                [
                  {"version_number": "1.1.0", "game_versions": ["1.21"]},
                  {"version_number": "2.0.0", "game_versions": ["1.22"]}
                ]""");
        assertEquals("1.1.0", UpdateChecker.findLatestCompatible(versions, "1.21.3").get("version_number").getAsString());
    }

    @Test
    void skipsVersionNumbersThatAreNotValid() {
        TestLog.log("UpdateChecker: skips version numbers that are not valid");
        JsonArray versions = array("""
                [
                  {"version_number": "1.1.0", "game_versions": ["1.21"]},
                  {"version_number": "banana", "game_versions": ["1.21"]},
                  {"version_number": "9.9", "game_versions": ["1.21"]}
                ]""");
        assertEquals("1.1.0", UpdateChecker.findLatestCompatible(versions, "1.21.3").get("version_number").getAsString());
    }

    @Test
    void findsNothingWhenNothingIsCompatible() {
        TestLog.log("UpdateChecker: finds nothing when nothing is compatible");
        assertNull(UpdateChecker.findLatestCompatible(array("[]"), "1.21.3"));
        assertNull(UpdateChecker.findLatestCompatible(
                array("[{\"version_number\": \"1.0.0\", \"game_versions\": [\"1.22\"]}]"), "1.21.3"));
    }

    // Choosing the file to download

    @Test
    void picksThePrimaryFile() throws IOException {
        TestLog.log("UpdateChecker: picks the primary file");
        JsonObject version = object("""
                {"files": [
                  {"filename": "sources.jar", "primary": false},
                  {"filename": "plugin.jar", "primary": true}
                ]}""");
        assertEquals("plugin.jar", UpdateChecker.getPrimaryFile(version).get("filename").getAsString());
    }

    @Test
    void picksTheFirstFileWhenNoneIsPrimary() throws IOException {
        TestLog.log("UpdateChecker: picks the first file when none is primary");
        JsonObject version = object("""
                {"files": [{"filename": "a.jar"}, {"filename": "b.jar"}]}""");
        assertEquals("a.jar", UpdateChecker.getPrimaryFile(version).get("filename").getAsString());
    }

    @Test
    void aVersionWithoutFilesCantBeDownloaded() {
        TestLog.log("UpdateChecker: a version without files can't be downloaded");
        assertThrows(IOException.class, () -> UpdateChecker.getPrimaryFile(object("{\"files\": []}")));
        assertThrows(IOException.class, () -> UpdateChecker.getPrimaryFile(object("{}")));
    }

    // Verifying the download

    @Test
    void calculatesSha512(@TempDir Path dir) throws IOException {
        TestLog.log("UpdateChecker: calculates SHA-512");
        Path file = dir.resolve("abc.txt");
        Files.writeString(file, "abc");
        assertEquals("ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a"
                + "2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f", UpdateChecker.sha512(file));
    }

    @Test
    void calculatesSha512OfAnEmptyFile(@TempDir Path dir) throws IOException {
        TestLog.log("UpdateChecker: calculates SHA-512 of an empty file");
        Path file = dir.resolve("empty.txt");
        Files.createFile(file);
        assertEquals("cf83e1357eefb8bdf1542850d66d8007d620e4050b5715dc83f4a921d36ce9ce"
                + "47d0d13c5d85f2b0ff8318d2877eec2f63b931bd47417a81a538327af927da3e", UpdateChecker.sha512(file));
    }

    @Test
    void calculatesSha512OfAFileLargerThanTheReadBuffer(@TempDir Path dir) throws IOException {
        TestLog.log("UpdateChecker: calculates SHA-512 of a file larger than the read buffer");
        Path file = dir.resolve("large.txt");
        Files.writeString(file, "a".repeat(20_000));
        assertEquals("4ac47b5804bb5178ecdca52aeceb71341d2f1f2b3e9fc622183920fde1ef16e1"
                + "7bc8b6ac49819968cdf8d122c8450afd74c0d482ec4068254fb13bd50f5551bf", UpdateChecker.sha512(file));
    }
}
