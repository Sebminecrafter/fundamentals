package io.github.sebminecrafter.fundamentals.IO;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// Placeholder register and parser
public class PlaceholderHelper {
    /// Matches a `%name%` placeholder, capturing `name`
    private static final Pattern PLACEHOLDER = Pattern.compile("%([A-Za-z0-9_-]+)%");
    /// The map of placeholders (trusted)
    private final Map<String, String> replace;
    /// The map of literals (untrusted)
    private final Map<String, String> literals;

    /// Creates a new {@code PlaceholderHelper} instance
    public PlaceholderHelper() {
        replace = new HashMap<>();
        literals = new HashMap<>();
    }

    /// Adds a placeholder (trusted)
    /// @param placeholder Bare placeholder name, without the surrounding % signs
    /// @param value The value to replace it with
    ///
    public void add(String placeholder, String value) {
        replace.put(placeholder, value);
    }

    /// Adds a placeholder whose value is inserted as plain text, after the message has been formatted.
    /// Use this for anything a player typed (names, messages), so it can't use colors, formatting or
    /// placeholders of its own. (untrusted)
    /// @param placeholder Bare placeholder name, without the surrounding % signs
    /// @param value The value to replace it with
    ///
    public void addLiteral(String placeholder, String value) {
        literals.put(placeholder, value);
    }

    /// Gets the replacements (trusted)
    /// @return A map of placeholders to values
    ///
    public Map<String, String> getReplace() {
        return replace;
    }

    /// Gets the literals (untrusted)
    /// @return A map of placeholders to values
    ///
    public Map<String, String> getLiterals() {
        return literals;
    }

    /// Replace every `%name%` in `text` with the corresponding value in `values`
    /// @param text Text containing %name% placeholders
    /// @param values Map of bare name to replacement value
    /// @return The string after replacements
    ///
    public static String apply(String text, Map<String, String> values) {
        if (text == null || text.indexOf('%') < 0 || values.isEmpty()) return text;
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String value = values.get(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(value != null ? value : m.group()));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
