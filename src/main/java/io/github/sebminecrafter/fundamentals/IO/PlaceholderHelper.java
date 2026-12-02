package io.github.sebminecrafter.fundamentals.IO;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Placeholder register and parser */
public class PlaceholderHelper {
    /** Matches a {@code %name%} placeholder, capturing {@code name} */
    private static final Pattern PLACEHOLDER = Pattern.compile("%([A-Za-z0-9_-]+)%");

    private final Map<String, String> replace;
    private final Map<String, String> literals;

    public PlaceholderHelper() {
        replace = new HashMap<>();
        literals = new HashMap<>();
    }

    /** @param placeholder bare placeholder name, without the surrounding % signs */
    public void add(String placeholder, String value) {
        replace.put(placeholder, value);
    }

    /**
     * Adds a placeholder whose value is inserted as plain text, after the message has been formatted.
     * Use this for anything a player typed (names, messages), so it can't use colors, formatting or
     * placeholders of its own. Only used by {@link Lang#getKey(String, PlaceholderHelper)}.
     *
     * @param placeholder bare placeholder name, without the surrounding % signs
     */
    public void addLiteral(String placeholder, String value) {
        literals.put(placeholder, value);
    }

    public Map<String, String> getReplace() {
        return replace;
    }

    public Map<String, String> getLiterals() {
        return literals;
    }

    public String parse(String text) {
        return apply(text, replace);
    }

    /**
     * Replace every {@code %name%} in {@code text} with the corresponding value in {@code values}
     *
     * @param text   text containing %name% placeholders
     * @param values map of bare name to replacement value
     */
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
