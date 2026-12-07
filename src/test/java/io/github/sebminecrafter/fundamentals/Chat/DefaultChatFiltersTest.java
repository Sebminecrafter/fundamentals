package io.github.sebminecrafter.fundamentals.Chat;

import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests the chat filters that are in the default config.yml */
class DefaultChatFiltersTest {
    private static ChatFilter filter;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void loadDefaultFilters() throws IOException {
        try (InputStream stream = DefaultChatFiltersTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(stream, "config.yml is missing from the resources");
            Map<String, Object> config = new Yaml().load(stream);
            Map<String, Object> enabled = (Map<String, Object>) config.get("enabled");
            Map<String, Object> chat = (Map<String, Object>) enabled.get("chat");
            Map<String, Object> filters = (Map<String, Object>) chat.get("filters");
            assertNotNull(filters, "enabled.chat.filters is missing from config.yml");

            Map<String, String> regexes = new LinkedHashMap<>();
            filters.forEach((name, regex) -> regexes.put(name, String.valueOf(regex)));
            filter = ChatFilter.compile(regexes, (name, error) -> {
                throw new AssertionError("Default filter " + name + " is invalid: " + error);
            });
        }
    }

    @Test
    void hasTheDefaultFilters() {
        TestLog.log("Default chat filters: has the profanity, slurs and sexual filters");
        assertFalse(filter.isEmpty());
        assertEquals("profanity", filter.firstMatch("shit"));
        assertEquals("slurs", filter.firstMatch("retard"));
        assertEquals("sexual", filter.firstMatch("pussy"));
    }

    @Test
    void blocksStrongLanguageIncludingDisguisedSpellings() {
        TestLog.log("Default chat filters: blocks strong language, including disguised spellings");
        for (String message : new String[]{"fuck", "F U C K", "f.u.c.k", "f*ck", "$h1t", "sh*t", "what the fuck",
                "you are a bitch!", "c*nt", "asshole", "motherfucker", "bullshit", "clusterfuck"}) {
            assertNotNull(filter.firstMatch(message), "should block: " + message);
        }
    }

    @Test
    void allowsMildLanguage() {
        TestLog.log("Default chat filters: allows mild language");
        for (String message : new String[]{"crap", "damn", "dang", "hell", "ass", "arse", "bastard", "piss",
                "bollocks", "dumbass", "jackass", "what the hell", "oh damn it", "this is crap"}) {
            assertNull(filter.firstMatch(message), "should allow: " + message);
        }
    }

    @Test
    void allowsNormalWordsThatContainFilteredLetters() {
        TestLog.log("Default chat filters: allows normal words that contain filtered letters");
        for (String message : new String[]{"hello", "class", "pass", "assassin", "grass", "shell", "cracker",
                "Scunthorpe", "peacock", "cocktail", "dickens", "spice", "assume", "I don't know", "good game"}) {
            assertNull(filter.firstMatch(message), "should allow: " + message);
        }
    }
}
