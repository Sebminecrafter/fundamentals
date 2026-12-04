package io.github.sebminecrafter.fundamentals.IO;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceholderHelperTest {
    @Test
    void replacesKnownPlaceholders() {
        assertEquals("Hello Steve, you have 3 homes",
                PlaceholderHelper.apply("Hello %player%, you have %count% homes",
                        Map.of("player", "Steve", "count", "3")));
    }

    @Test
    void replacesAdjacentPlaceholders() {
        assertEquals("12", PlaceholderHelper.apply("%a%%b%", Map.of("a", "1", "b", "2")));
    }

    @Test
    void leavesUnknownPlaceholdersAlone() {
        assertEquals("Hello %unknown%", PlaceholderHelper.apply("Hello %unknown%", Map.of("player", "Steve")));
    }

    @Test
    void returnsTheTextWhenThereIsNothingToReplace() {
        assertNull(PlaceholderHelper.apply(null, Map.of("a", "b")));
        assertEquals("no placeholders", PlaceholderHelper.apply("no placeholders", Map.of("a", "b")));
        assertEquals("%a%", PlaceholderHelper.apply("%a%", Map.of()));
    }

    @Test
    void ignoresPercentSignsThatAreNotPlaceholders() {
        assertEquals("100% sure", PlaceholderHelper.apply("100% sure", Map.of("sure", "x")));
        assertEquals("50 % and 60 %", PlaceholderHelper.apply("50 % and 60 %", Map.of("and", "x")));
    }

    @Test
    void insertsValuesAsTheyAreEvenWithRegexReplacementCharacters() {
        assertEquals("[$1 \\0 $]", PlaceholderHelper.apply("[%v%]", Map.of("v", "$1 \\0 $")));
    }

    @Test
    void doesNotExpandPlaceholdersInsideValues() {
        // A value that looks like a placeholder must not be replaced again
        assertEquals("%b%", PlaceholderHelper.apply("%a%", Map.of("a", "%b%", "b", "X")));
    }

    @Test
    void literalsAreKeptSeparateFromReplacements() {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("trusted", "1");
        helper.addLiteral("typed", "2");

        assertEquals(Map.of("trusted", "1"), helper.getReplace());
        assertEquals(Map.of("typed", "2"), helper.getLiterals());
        assertTrue(helper.getReplace().get("typed") == null);
    }
}
