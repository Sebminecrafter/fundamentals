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

public class Lang {
    private final JavaPlugin plugin;
    private final MiniMessage miniMessage;
    private final LegacyComponentSerializer legacy;
    private final Pattern GRADIENT;
    private final boolean papi_enabled;
    /** Replaced as a whole when reloading and never changed after, so it can be read from other threads. */
    private volatile YamlConfiguration config;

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

    public void loadConfig() {
        this.config = YamlLoader.load(plugin, Main.logger, "lang.yml");
    }

    public String formatColors(String input) {
        if (input == null || input.isEmpty()) return input;

        // 1. Expand <gradient:#hex:#hex[...]>text</gradient> to §x sequences
        Matcher m = GRADIENT.matcher(input);
        StringBuilder gb = new StringBuilder();
        while (m.find()) {
            String[] stopHex = m.group(1).substring(1).split(":");
            List<Integer> stops = new ArrayList<>();
            for (String h : stopHex) stops.add(Integer.parseInt(h.substring(1), 16));

            String text = m.group(2);
            List<Integer> vis = new ArrayList<>();
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '§') { i += (i + 1 < text.length() && Character.toLowerCase(text.charAt(i + 1)) == 'x') ? 13 : 1; }
                else vis.add(i);
            }

            StringBuilder grad = new StringBuilder();
            int last = 0;
            for (int p = 0; p < vis.size(); p++) {
                int idx = vis.get(p);
                grad.append(text, last, idx);
                String hex = getHex(vis, p, stops);
                StringBuilder code = new StringBuilder("§x");
                for (char ch : hex.toCharArray()) code.append('§').append(ch);
                grad.append(code).append(text.charAt(idx));
                last = idx + 1;
            }
            if (last < text.length()) grad.append(text, last, text.length());
            m.appendReplacement(gb, Matcher.quoteReplacement(grad.toString()));
        }
        m.appendTail(gb);

        // 2. Hide pre-built §x sequences from MiniMessage, parse remaining tags, then restore
        String afterMini = legacy.serialize(miniMessage.deserialize(
                gb.toString().replace("§", "\uE000")
        )).replace("\uE000", "§");

        // 3. Translate & codes last so § never enters MiniMessage's parser
        return ChatColor.translateAlternateColorCodes('&', afterMini);
    }

    private static @NonNull String getHex(List<Integer> vis, double p, List<Integer> stops) {
        double t = vis.size() == 1 ? 0 : p / (vis.size() - 1);
        double s = t * (stops.size() - 1);
        int lo = (int) s, hi = Math.min(lo + 1, stops.size() - 1);
        double f = s - lo;
        int a = stops.get(lo), b = stops.get(hi);
        int r = lerp((a >> 16) & 0xFF, (b >> 16) & 0xFF, f);
        int g = lerp((a >> 8) & 0xFF, (b >> 8) & 0xFF, f);
        int bl = lerp(a & 0xFF, b & 0xFF, f);
        return String.format("%06X", (r << 16) | (g << 8) | bl);
    }

    /** The value {@code f} (0 to 1) of the way from {@code from} to {@code to}, for one color channel */
    private static int lerp(int from, int to, double f) {
        return (int) Math.round(from + (to - from) * f);
    }

    /** Get the translation for `key`
     * @param key The translation key path (like `command.example.response`)
     * */
    public String getKey(String key) {
        String string = _getKey(key);
        string = parsePapi(string);
        string = formatColors(string);
        return string;
    }

    /** Get the translation for `key`, with placeholders
     * @param key The translation key path (like `command.example.response`)
     * @param replacements Map of placeholder name (like `player`) to replacement; matches `%player%` in the lang file
     *  */
    public String getKey(String key, Map<String, String> replacements) {
        String string = _getKey(key);
        string = PlaceholderHelper.apply(string, replacements);
        string = parsePapi(string);
        string = formatColors(string);
        return string;
    }

    /** Gets a key with the placeholders and the literals (see {@link PlaceholderHelper#addLiteral}) of {@code helper}. */
    public String getKey(String key, PlaceholderHelper helper) {
        return getKey(key, helper.getReplace(), helper.getLiterals());
    }

    /**
     * Get the translation for `key`, with different placeholders.
     *
     * @param replacements trusted placeholders, done before color formatting
     * @param literals     untrusted text, done after color formatting
     */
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

    // Internal method to simplify code
    private String _getKey(String key) {
        String crKey = config.getString(key);
        if (crKey == null) crKey = key;
        return crKey;
    }

    /** PlaceholderAPI parsing */
    private String parsePapi(String input) {
        if (!papi_enabled || input == null || input.isEmpty()) return input;
        return PlaceholderAPI.setPlaceholders(null, input);
    }
}
