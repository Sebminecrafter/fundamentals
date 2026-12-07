package io.github.sebminecrafter.fundamentals.Chat;

import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatFilterTest {
    private static ChatFilter compile(Map<String, String> regexes) {
        return ChatFilter.compile(regexes, (name, error) -> {
            throw new AssertionError("Unexpected invalid filter " + name + ": " + error);
        });
    }

    @Test
    void returnsTheNameOfTheMatchingFilter() {
        TestLog.log("ChatFilter: returns the name of the matching filter");
        Map<String, String> regexes = new LinkedHashMap<>();
        regexes.put("colors", "red|blue");
        regexes.put("fruit", "apple");
        ChatFilter filter = compile(regexes);
        assertEquals("fruit", filter.firstMatch("I like an apple"));
        assertEquals("colors", filter.firstMatch("so blue"));
    }

    @Test
    void returnsTheFirstFilterWhenSeveralMatch() {
        TestLog.log("ChatFilter: returns the first filter when several match");
        Map<String, String> regexes = new LinkedHashMap<>();
        regexes.put("first", "apple");
        regexes.put("second", "apple");
        assertEquals("first", compile(regexes).firstMatch("apple"));
    }

    @Test
    void matchesAnywhereInTheMessageIgnoringCase() {
        TestLog.log("ChatFilter: matches anywhere in the message, ignoring case");
        ChatFilter filter = compile(Map.of("word", "banana"));
        assertEquals("word", filter.firstMatch("I ate a BaNaNa today"));
    }

    @Test
    void noMatchReturnsNull() {
        TestLog.log("ChatFilter: no match returns null");
        ChatFilter filter = compile(Map.of("word", "banana"));
        assertNull(filter.firstMatch("I ate an apple today"));
    }

    @Test
    void blankRegexesAreSkippedWithoutAnError() {
        TestLog.log("ChatFilter: blank regexes are skipped without an error");
        Map<String, String> regexes = new LinkedHashMap<>();
        regexes.put("empty", "");
        regexes.put("spaces", "   ");
        ChatFilter filter = compile(regexes);
        assertTrue(filter.isEmpty());
        assertNull(filter.firstMatch("anything at all"));
    }

    @Test
    void invalidRegexesAreReportedAndSkipped() {
        TestLog.log("ChatFilter: invalid regexes are reported and skipped");
        Map<String, String> regexes = new LinkedHashMap<>();
        regexes.put("broken", "(unclosed");
        regexes.put("working", "apple");
        List<String> reported = new ArrayList<>();
        ChatFilter filter = ChatFilter.compile(regexes, (name, error) -> reported.add(name));
        assertEquals(List.of("broken"), reported);
        assertFalse(filter.isEmpty());
        assertEquals("working", filter.firstMatch("an apple"));
    }

    @Test
    void noFiltersMatchNothing() {
        TestLog.log("ChatFilter: no filters match nothing");
        ChatFilter filter = compile(Map.of());
        assertTrue(filter.isEmpty());
        assertNull(filter.firstMatch("anything at all"));
    }
}
