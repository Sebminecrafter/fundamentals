package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.Main;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// The configuration for messages for Fundamentals
public class Lang {
    /// The main plugin instance
    private final JavaPlugin plugin;
    /// The {@link MiniMessage} instance for parsing colors
    private final MiniMessage miniMessage;
    /// The {@link LegacyComponentSerializer} instance for serializing colors
    private final LegacyComponentSerializer legacy;
    /// The regex {@link Pattern} for MiniMessage gradients
    private final Pattern GRADIENT;
    /// Whether PlaceholderAPI is enabled/detected
    private final boolean papi_enabled;
    /// Replaced as a whole when reloading and never changed after, so it can be read from other threads.
    private volatile YamlConfiguration config;

    /// Creates a new {@code Lang} instance
    /// @param plugin The main plugin instance
    ///
    public Lang(JavaPlugin plugin) {
        this.plugin = plugin;
        loadConfig();
        this.miniMessage = MiniMessage.miniMessage(MiniMessage.Preset.NON_INTERACTABLE);
        this.legacy = LegacyComponentSerializer.builder()
                .character('§').hexColors().useUnusualXRepeatedCharacterHexFormat().build();
        this.GRADIENT = Pattern.compile(
                "<gradient((?::#[0-9A-Fa-f]{6})+)>(.*?)</gradient>", Pattern.DOTALL);
        this.papi_enabled = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    /// Loads/updates the current config state from file
    public void loadConfig() {
        this.config = YamlLoader.load(plugin, Main.logger, "lang.yml");
    }

    /// Formats a message with colors.
    /// @param input The message to format
    /// @return The formatted message using `§` sequences
    ///
    public String formatColors(String input) {
        if (input == null || input.isEmpty()) return input;

        // 1. Expand <gradient:#hex:#hex[...]>text</gradient> into §x sequences
        Matcher gradientMatcher = GRADIENT.matcher(input);
        StringBuilder gradientBuilder = new StringBuilder();

        while (gradientMatcher.find()) {
            String[] hexColorStops = gradientMatcher.group(1).substring(1).split(":");

            List<Integer> colorStops = new ArrayList<>();
            for (String hexColor : hexColorStops) {
                colorStops.add(Integer.parseInt(hexColor.substring(1), 16));
            }

            String gradientText = gradientMatcher.group(2);

            // Find indices of visible characters, skipping existing color codes
            List<Integer> visibleCharacterIndices = new ArrayList<>();

            for (int textIndex = 0; textIndex < gradientText.length(); textIndex++) {
                if (gradientText.charAt(textIndex) == '§') {
                    boolean isHexColor = textIndex + 1 < gradientText.length()
                            && Character.toLowerCase(gradientText.charAt(textIndex + 1)) == 'x';

                    textIndex += isHexColor ? 13 : 1;
                } else {
                    visibleCharacterIndices.add(textIndex);
                }
            }

            StringBuilder formattedGradient = new StringBuilder();
            int lastProcessedIndex = 0;

            for (int characterIndex = 0; characterIndex < visibleCharacterIndices.size(); characterIndex++) {
                int textIndex = visibleCharacterIndices.get(characterIndex);

                formattedGradient.append(gradientText, lastProcessedIndex, textIndex);

                String hexColor = getHex(visibleCharacterIndices, characterIndex, colorStops);

                // Convert hex color into Minecraft's §x§R§R§G§G§B§B format
                StringBuilder colorCode = new StringBuilder("§x");
                for (char hexDigit : hexColor.toCharArray()) {
                    colorCode.append('§').append(hexDigit);
                }

                formattedGradient.append(colorCode).append(gradientText.charAt(textIndex));
                lastProcessedIndex = textIndex + 1;
            }

            if (lastProcessedIndex < gradientText.length()) {
                formattedGradient.append(gradientText, lastProcessedIndex, gradientText.length());
            }

            gradientMatcher.appendReplacement(
                    gradientBuilder,
                    Matcher.quoteReplacement(formattedGradient.toString())
            );
        }

        gradientMatcher.appendTail(gradientBuilder);

        // 2. Hide existing § color codes from MiniMessage, then restore them
        String formattedMessage = legacy.serialize(
                miniMessage.deserialize(gradientBuilder.toString().replace("§", "\uE000"))
        ).replace("\uE000", "§");

        // 3. Translate & codes last so § never enters MiniMessage's parser
        return ChatColor.translateAlternateColorCodes('&', formattedMessage);
    }

    /// Calculates the interpolated hex color at a given character position.
    ///
    /// @param visibleCharacterIndices Indices of visible characters in the gradient text
    /// @param characterIndex Position of the character in the gradient
    /// @param colorStops Hex colors defining the gradient
    /// @return The interpolated six-digit hex color
    ///
    private static @NonNull String getHex(
            List<Integer> visibleCharacterIndices,
            double characterIndex,
            List<Integer> colorStops
    ) {
        double gradientProgress = visibleCharacterIndices.size() == 1
                ? 0
                : characterIndex / (visibleCharacterIndices.size() - 1);

        double colorStopPosition = gradientProgress * (colorStops.size() - 1);

        int lowerStopIndex = (int) colorStopPosition;
        int upperStopIndex = Math.min(lowerStopIndex + 1, colorStops.size() - 1);

        double interpolationFactor = colorStopPosition - lowerStopIndex;

        int startColor = colorStops.get(lowerStopIndex);
        int endColor = colorStops.get(upperStopIndex);

        int red = lerp((startColor >> 16) & 0xFF, (endColor >> 16) & 0xFF, interpolationFactor);
        int green = lerp((startColor >> 8) & 0xFF, (endColor >> 8) & 0xFF, interpolationFactor);
        int blue = lerp(startColor & 0xFF, endColor & 0xFF, interpolationFactor);

        int interpolatedColor = (red << 16) | (green << 8) | blue;

        return String.format("%06X", interpolatedColor);
    }

    /// Linearly interpolates between two color channel values.
    ///
    /// @param start The starting channel value
    /// @param end The ending channel value
    /// @param interpolationFactor The interpolation progress, from `0.0` (start) to `1.0` (end)
    /// @return The interpolated channel value, rounded to the nearest integer
    ///
    private static int lerp(int start, int end, double interpolationFactor) {
        return (int) Math.round(start + (end - start) * interpolationFactor);
    }


    /// Get the translation for `key`
    /// @param key The translation key path (like `command.example.response`)
    /// @return The value of `key`
    ///
    public String getKey(String key) {
        String string = _getKey(key);
        string = parsePapi(string);
        string = formatColors(string);
        return string;
    }

    /// Get the translation for `key`, with placeholders
    /// @param key The translation key path (like `command.example.response`)
    /// @param replacements Map of placeholder name (like `player`) to replacement; matches `%player%` in the lang file
    /// @return The value of `key`, with replacements applied
    ///
    public String getKey(String key, Map<String, String> replacements) {
        String string = _getKey(key);
        string = PlaceholderHelper.apply(string, replacements);
        string = parsePapi(string);
        string = formatColors(string);
        return string;
    }

    /// Get the translation for `key`, with placeholders and/or literals
    /// @param key The translation key path (like `command.example.response`)
    /// @param helper A {@link PlaceholderHelper} to apply literals and replacements from
    /// @return The value of `key`, with replacements applied
    ///
    public String getKey(String key, PlaceholderHelper helper) {
        return getKey(key, helper.getReplace(), helper.getLiterals());
    }

    /// Get the translation for `key`, with placeholders and/or literals
    /// @param key The translation key path (like `command.example.response`)
    /// @param replacements Trusted placeholders, done before color formatting
    /// @param literals Untrusted text, done after color formatting
    /// @return The value of `key`, with replacements applied
    ///
    public String getKey(String key, Map<String, String> replacements, Map<String, String> literals) {
        String string = _getKey(key);

        Map<String, String> combined = new HashMap<>(replacements);
        List<String> tokens = new ArrayList<>();
        List<String> values = new ArrayList<>();

        for (Map.Entry<String, String> entry : literals.entrySet()) {
            String token = "\uE001" + tokens.size() + "\uE002";
            tokens.add(token);
            values.add(entry.getValue());
            combined.put(entry.getKey(), token);
        }

        string = PlaceholderHelper.apply(string, combined);
        string = parsePapi(string);
        string = formatColors(string);

        for (int i = 0; i < tokens.size(); i++) {
            string = string.replace(tokens.get(i), values.get(i));
        }

        return string;
    }

    /// Internal method to just get a key
    /// @param key The key to get
    /// @return The value of the key in the config
    ///
    private String _getKey(String key) {
        String crKey = config.getString(key);
        if (crKey == null) crKey = key;
        return crKey;
    }

    /// Parses a string with PlaceholderAPI
    /// @param input The string to parse
    /// @return The string after parsing with PlaceholderAPI
    ///
    private String parsePapi(String input) {
        if (!papi_enabled || input == null || input.isEmpty()) return input;
        return PlaceholderAPI.setPlaceholders(null, input);
    }
}
