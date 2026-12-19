package io.github.sebminecrafter.fundamentals.Checks;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.Main;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Checks for compatible plugin releases and can stage a verified update jar.
public class UpdateChecker {
    /// Pattern for plugin semantic versions with an optional snapshot suffix.
    private static final Pattern VERSION = Pattern.compile(
            "^(\\d+)\\.(\\d+)\\.(\\d+)(-SNAPSHOT)?$",
            Pattern.CASE_INSENSITIVE);

    /// Pattern for supported Minecraft release, pre-release, and snapshot versions.
    private static final Pattern MC_VERSION = Pattern.compile(
            "^(?:\\d+\\.\\d+(?:\\.\\d+)?(?:-(?:pre|rc)\\d+)?|\\d{2}w\\d{2}[a-z])$",
            Pattern.CASE_INSENSITIVE);

    /// Pattern for Minecraft snapshot versions.
    private static final Pattern SNAPSHOT = Pattern.compile("^(\\d{2})w(\\d{2})([a-z])$");
    /// Pattern for pre-release and release-candidate suffixes.
    private static final Pattern PRE_RELEASE = Pattern.compile("^(pre|rc)(\\d+)$");
    /// Prevents simultaneous update checks and downloads.
    private final AtomicBoolean busy = new AtomicBoolean(false);
    /// Version already staged for installation, if any.
    private volatile String stagedVersion = null;

    /// Plugin instance used for metadata, scheduling, and update-folder access.
    private final Main plugin;
    /// Modrinth project identifier for this plugin.
    private final String projectId;

    /// Creates an update checker for a Modrinth project.
    ///
    /// @param plugin    the plugin instance
    /// @param projectId the Modrinth project identifier
    public UpdateChecker(Main plugin, String projectId) {
        this.plugin = plugin;
        this.projectId = projectId;
    }

    /// Checks for a compatible update and reports the result to the log.
    public void check() {
        run(null, false);
    }

    /// Checks for a compatible update and reports the result to a sender.
    ///
    /// @param sender the command sender to notify
    public void check(CommandSender sender) {
        run(sender, false);
    }

    /// Checks for an update and stages it for installation when one is available.
    ///
    /// @param sender the command sender to notify
    public void update(CommandSender sender) {
        run(sender, true);
    }

    /// Starts an asynchronous update check, optionally downloading the release.
    ///
    /// @param sender  the sender to notify, or {@code null} to log messages
    /// @param install whether to download and stage a compatible update
    private void run(CommandSender sender, boolean install) {
        String serverVersion = serverVersionFrom(Bukkit.getBukkitVersion());
        String currentVersion = plugin.getDescription().getVersion();

        if (!MC_VERSION.matcher(serverVersion).matches()
                || !VERSION.matcher(currentVersion).matches()) {
            sendKey(sender, Level.WARNING, "update-checker.unknown-version",
                    Map.of("mc", serverVersion, "cur", currentVersion));
            return;
        }

        if (!busy.compareAndSet(false, true)) {
            sendKey(sender, Level.INFO, "update-checker.already-running");
            return;
        }

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Optional<JsonObject> newer = checkForUpdates(sender, serverVersion, currentVersion, install);
                if (install && newer.isPresent()) {
                    installUpdate(sender, newer.get());
                }
            } finally {
                busy.set(false);
            }
        });
    }

    /// Sends a message to the sender on the main thread, or logs it when no sender
    /// exists.
    ///
    /// @param sender  the recipient, or {@code null} to log
    /// @param level   the log level
    /// @param message the message to send or log
    private void send(CommandSender sender, Level level, String message) {
        if (sender == null) {
            logger.log(level, message);
        } else {
            Bukkit.getScheduler().runTask(plugin, () -> Commands.safeSend(sender, message));
        }
    }

    // lang key helpers
    /// Sends a localized message with no substitutions.
    ///
    /// @param sender the recipient, or {@code null} to log
    /// @param level  the log level
    /// @param key    the language key
    private void sendKey(CommandSender sender, Level level, String key) {
        send(sender, level, lang.getKey(key));
    }

    /// Sends a localized message with replacements.
    ///
    /// @param sender       the recipient, or {@code null} to log
    /// @param level        the log level
    /// @param key          the language key
    /// @param replacements placeholder values to substitute
    private void sendKey(CommandSender sender, Level level, String key,
            Map<String, String> replacements) {
        send(sender, level, lang.getKey(key, replacements));
    }

    /// Sends a localized warning with replacements and literal values.
    ///
    /// @param sender       the recipient, or {@code null} to log
    /// @param key          the language key
    /// @param replacements placeholder values to substitute
    /// @param literals     literal values to substitute
    private void sendKey(CommandSender sender, String key,
            Map<String, String> replacements, Map<String, String> literals) {
        send(sender, Level.WARNING, lang.getKey(key, replacements, literals));
    }

    /// Requests compatible releases and selects one newer than the installed
    /// version.
    ///
    /// @param sender         the sender to notify, or {@code null} to log
    /// @param serverVersion  the normalized Minecraft server version
    /// @param currentVersion the installed plugin version
    /// @param install        whether an available update should be downloaded
    /// @return the newest compatible release when it is newer, otherwise empty
    private Optional<JsonObject> checkForUpdates(CommandSender sender, String serverVersion,
            String currentVersion, boolean install) {
        try {
            String loaders = URLEncoder.encode(
                    "[\"paper\",\"spigot\",\"bukkit\"]",
                    StandardCharsets.UTF_8);

            String url = "https://api.modrinth.com/v2/project/"
                    + projectId
                    + "/version?loaders=" + loaders
                    + "&include_changelog=false";

            HttpResponse<String> response;

            try (HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build()) {

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", buildUserAgent())
                        .GET()
                        .build();

                response = client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());
            }

            if (response.statusCode() != 200) {
                sendKey(sender, Level.WARNING, "update-checker.http-error",
                        Map.of("code", String.valueOf(response.statusCode())));
                return Optional.empty();
            }

            JsonArray versions = JsonParser.parseString(response.body())
                    .getAsJsonArray();

            JsonObject latestObject = findLatestCompatible(versions, serverVersion);

            if (latestObject == null) {
                sendKey(sender, Level.INFO, "update-checker.none-compatible");
                return Optional.empty();
            }
            String latestVersion = latestObject.get("version_number").getAsString();

            if (isNewerPluginVersion(latestVersion, currentVersion)) {
                if (latestVersion.equals(stagedVersion)) {
                    sendKey(sender, Level.INFO, "update-checker.already-downloaded",
                            Map.of("new", latestVersion));
                    return Optional.empty();
                }

                PlaceholderHelper helper = new PlaceholderHelper();
                helper.add("cur", currentVersion);
                helper.add("new", latestVersion);
                helper.add("url", "https://modrinth.com/plugin/" + projectId);

                sendKey(sender, Level.WARNING, "update-checker.found", helper.getReplace());
                // Only hint at /fundamentals update when we're not already downloading
                if (!install) {
                    sendKey(sender, Level.WARNING, "update-checker.hint");
                }
                return Optional.of(latestObject);
            } else {
                sendKey(sender, Level.INFO, "update-checker.up-to-date");
                return Optional.empty();
            }
        } catch (Exception e) {
            sendKey(sender, "update-checker.check-failed",
                    Map.of(), Map.of("error", String.valueOf(e.getMessage())));
            return Optional.empty();
        }
    }

    /// Gets the Minecraft version from `Bukkit.getBukkitVersion()`, like `1.21.3`
    /// from
    /// `1.21.3-R0.1-SNAPSHOT`.
    ///
    /// @param bukkitVersion the version string reported by Bukkit
    /// @return the normalized Minecraft version
    static String serverVersionFrom(String bukkitVersion) {
        return bukkitVersion
                .split("-")[0]
                .replaceFirst("\\.build\\.\\d+$", "");
    }

    /// Finds the newest release in `versions` (the version list of a Modrinth
    /// project)
    /// that supports `serverVersion`. Versions with a version number that isn't
    /// valid are skipped.
    ///
    /// @param versions      the Modrinth version array
    /// @param serverVersion the Minecraft version to support
    /// @return the version, or `null` if there is none
    ///
    static JsonObject findLatestCompatible(JsonArray versions, String serverVersion) {
        String latestVersion = null;
        JsonObject latestObject = null;

        for (int i = 0; i < versions.size(); i++) {
            JsonObject version = versions.get(i).getAsJsonObject();
            String versionNumber = version.get("version_number").getAsString();

            if (!VERSION.matcher(versionNumber).matches()) {
                continue;
            }

            JsonArray gameVersions = version.getAsJsonArray("game_versions");

            if (!supportsServer(gameVersions, serverVersion)) {
                continue;
            }

            if (latestVersion == null
                    || isNewerPluginVersion(versionNumber, latestVersion)) {
                latestVersion = versionNumber;
                latestObject = version;
            }
        }

        return latestObject;
    }

    /// Checks whether a release's game-version list supports the requested server
    /// version.
    ///
    /// @param gameVersions  the release's game-version array
    /// @param serverVersion the server version to check
    /// @return {@code true} if a listed valid version is compatible
    static boolean supportsServer(JsonArray gameVersions, String serverVersion) {
        if (gameVersions == null) {
            return false;
        }

        for (int i = 0; i < gameVersions.size(); i++) {
            String version = gameVersions.get(i).getAsString();

            if (!MC_VERSION.matcher(version).matches()) {
                continue;
            }

            if (compareVersion(version, serverVersion) <= 0) {
                return true;
            }
        }

        return false;
    }

    /// Compares two supported Minecraft version strings.
    ///
    /// @param a the first version
    /// @param b the second version
    /// @return a negative number, zero, or a positive number as {@code a} is older,
    ///         equal, or newer
    static int compareVersion(String a, String b) {
        return Long.compare(
                minecraftVersionNumber(a),
                minecraftVersionNumber(b));
    }

    /// Builds the HTTP user-agent value from plugin metadata.
    ///
    /// @return the user-agent string
    private String buildUserAgent() {
        String userAgent = plugin.getName() + "/" + plugin.getDescription().getVersion();
        String website = plugin.getDescription().getWebsite();
        if (website != null && !website.isBlank())
            userAgent += " (" + website + ")";
        return userAgent;
    }

    /// Converts a supported Minecraft version into a sortable numeric value.
    ///
    /// @param version the version string to convert
    /// @return a number whose ordering follows the supported version ordering
    static long minecraftVersionNumber(String version) {
        String lower = version.toLowerCase(Locale.ROOT);

        Matcher snapshot = SNAPSHOT.matcher(lower);
        if (snapshot.matches()) {
            long year = Long.parseLong(snapshot.group(1));
            long week = Long.parseLong(snapshot.group(2));
            long revision = snapshot.group(3).charAt(0) - 'a';
            return year * 1_000_000_000L + week * 1_000L + revision;
        }

        String[] halves = lower.split("-", 2);
        String[] parts = halves[0].split("\\.");

        long major = Long.parseLong(parts[0]);
        long minor = Long.parseLong(parts[1]);
        long patch = parts.length > 2 ? Long.parseLong(parts[2]) : 0;

        long stage = 999; // a full release sorts after its pre-releases and RCs
        if (halves.length > 1) {
            Matcher pre = PRE_RELEASE.matcher(halves[1]);
            if (pre.matches()) {
                stage = ("pre".equals(pre.group(1)) ? 100 : 200) + Long.parseLong(pre.group(2));
            }
        }

        return major * 1_000_000_000L
                + minor * 1_000_000L
                + patch * 1_000L
                + stage;
    }

    /// Checks whether one plugin version is newer than another.
    ///
    /// @param a the candidate version
    /// @param b the installed or comparison version
    /// @return {@code true} if {@code a} is newer than {@code b}
    /// @throws IllegalArgumentException if either version is invalid
    static boolean isNewerPluginVersion(String a, String b) {
        Matcher first = VERSION.matcher(a);
        Matcher second = VERSION.matcher(b);

        if (!first.matches() || !second.matches()) {
            throw new IllegalArgumentException("Invalid plugin version");
        }

        for (int i = 1; i <= 3; i++) {
            long firstNumber = Long.parseLong(first.group(i));
            long secondNumber = Long.parseLong(second.group(i));

            if (firstNumber != secondNumber) {
                return firstNumber > secondNumber;
            }
        }

        boolean aSnapshot = first.group(4) != null;
        boolean bSnapshot = second.group(4) != null;

        return bSnapshot && !aSnapshot;
    }

    /// Moves a verified download into the server's update directory.
    ///
    /// @param downloaded the verified temporary jar
    /// @throws IOException if the jar cannot be moved into the update directory
    private void stageUpdate(Path downloaded) throws IOException {
        Path updateDir = Bukkit.getUpdateFolderFile().toPath();
        Files.createDirectories(updateDir);
        Path target = updateDir.resolve(plugin.getJarName());
        try {
            Files.move(downloaded, target,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(downloaded, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /// Downloads and stages the primary jar for a release.
    ///
    /// @param sender  the sender to notify, or {@code null} to log
    /// @param version the selected Modrinth release object
    private void installUpdate(CommandSender sender, JsonObject version) {
        String versionNumber = version.get("version_number").getAsString();

        // A newer release than the staged one is allowed to replace it
        if (versionNumber.equals(stagedVersion)) {
            sendKey(sender, Level.INFO, "update-checker.already-downloaded",
                    Map.of("new", versionNumber));
            return;
        }

        try {
            JsonObject file = getPrimaryFile(version);

            String filename = file.get("filename").getAsString();
            if (!filename.toLowerCase(Locale.ROOT).endsWith(".jar")) {
                throw new IOException("Primary file is not a jar: " + filename);
            }

            sendKey(sender, Level.INFO, "update-checker.downloading", Map.of("new", versionNumber));
            Path verified = downloadAndVerify(file);
            try {
                stageUpdate(verified);
            } catch (IOException | RuntimeException e) {
                // Don't leave the download behind in the update folder
                try {
                    Files.deleteIfExists(verified);
                } catch (IOException cleanupError) {
                    e.addSuppressed(cleanupError);
                }
                throw e;
            }

            stagedVersion = versionNumber;
            sendKey(sender, Level.INFO, "update-checker.downloaded", Map.of("new", versionNumber));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sendKey(sender, Level.WARNING, "update-checker.interrupted");
        } catch (Exception e) {
            sendKey(sender, "update-checker.failed",
                    Map.of(), Map.of("error", String.valueOf(e.getMessage())));
        }
    }

    /// Selects the primary file from a release, falling back to its first file.
    ///
    /// @param version the Modrinth release object
    /// @return the primary file object
    /// @throws IOException if the release contains no files
    static JsonObject getPrimaryFile(JsonObject version) throws IOException {
        JsonArray files = version.getAsJsonArray("files");
        if (files == null || files.isEmpty())
            throw new IOException("Version has no files");

        for (int i = 0; i < files.size(); i++) {
            JsonObject f = files.get(i).getAsJsonObject();
            if (f.has("primary") && f.get("primary").getAsBoolean())
                return f;
        }
        return files.get(0).getAsJsonObject();
    }

    /// downloads a file then verifies with sha512
    ///
    /// @param file the Modrinth file metadata
    /// @return the path to the verified temporary download
    /// @throws IOException          if downloading or hash verification fails
    /// @throws InterruptedException if the download is interrupted
    private Path downloadAndVerify(JsonObject file) throws IOException, InterruptedException {
        String url = file.get("url").getAsString();
        JsonObject hashes = file.getAsJsonObject("hashes");
        if (hashes == null || !hashes.has("sha512")) {
            throw new IOException("No sha512 hash provided, refusing to install");
        }
        String expected = hashes.get("sha512").getAsString();

        Path updateDir = Bukkit.getUpdateFolderFile().toPath();
        Files.createDirectories(updateDir);
        Path tmp = Files.createTempFile(updateDir, "download-", ".tmp");

        try (HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()) {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMinutes(2))
                    .header("User-Agent", buildUserAgent())
                    .GET()
                    .build();

            HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(tmp));
            if (response.statusCode() != 200) {
                throw new IOException("Download returned HTTP " + response.statusCode());
            }

            String actual = sha512(tmp);
            if (!actual.equalsIgnoreCase(expected)) {
                throw new IOException("Hash mismatch, download discarded");
            }
            return tmp;
        } catch (IOException | InterruptedException | RuntimeException e) {
            Files.deleteIfExists(tmp); // never leave a bad file behind
            throw e;
        }
    }

    /// Calculates the SHA-512 digest of a file.
    ///
    /// @param file the file to hash
    /// @return the lowercase hexadecimal digest
    /// @throws IOException if the file cannot be read or SHA-512 is unavailable
    static String sha512(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("SHA-512");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1)
                md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }
}
