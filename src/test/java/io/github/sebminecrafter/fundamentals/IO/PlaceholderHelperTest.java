package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlaceholderHelperTest {
    @Test
    void replacesKnownPlaceholders() {
        TestLog.log("PlaceholderHelper: replaces known placeholders");
        assertEquals("Hello Steve, you have 3 homes",
                PlaceholderHelper.apply("Hello %player%, you have %count% homes",
                        Map.of("player", "Steve", "count", "3")));
    }

    @Test
    void replacesAdjacentPlaceholders() {
        TestLog.log("PlaceholderHelper: replaces adjacent placeholders");
        assertEquals("12", PlaceholderHelper.apply("%a%%b%", Map.of("a", "1", "b", "2")));
    }

    @Test
    void leavesUnknownPlaceholdersAlone() {
        TestLog.log("PlaceholderHelper: leaves unknown placeholders alone");
        assertEquals("Hello %unknown%", PlaceholderHelper.apply("Hello %unknown%", Map.of("player", "Steve")));
    }

    @Test
    void returnsTheTextWhenThereIsNothingToReplace() {
        TestLog.log("PlaceholderHelper: returns the text when there is nothing to replace");
        assertNull(PlaceholderHelper.apply(null, Map.of("a", "b")));
        assertEquals("no placeholders", PlaceholderHelper.apply("no placeholders", Map.of("a", "b")));
        assertEquals("%a%", PlaceholderHelper.apply("%a%", Map.of()));
    }

    @Test
    void ignoresPercentSignsThatAreNotPlaceholders() {
        TestLog.log("PlaceholderHelper: ignores percent signs that are not placeholders");
        assertEquals("100% sure", PlaceholderHelper.apply("100% sure", Map.of("sure", "x")));
        assertEquals("50 % and 60 %", PlaceholderHelper.apply("50 % and 60 %", Map.of("and", "x")));
    }

    @Test
    void insertsValuesAsTheyAreEvenWithRegexReplacementCharacters() {
        TestLog.log("PlaceholderHelper: inserts values as they are even with regex replacement characters");
        assertEquals("[$1 \\0 $]", PlaceholderHelper.apply("[%v%]", Map.of("v", "$1 \\0 $")));
    }

    @Test
    void doesNotExpandPlaceholdersInsideValues() {
        TestLog.log("PlaceholderHelper: does not expand placeholders inside values");
        // A value that looks like a placeholder must not be replaced again
        assertEquals("%b%", PlaceholderHelper.apply("%a%", Map.of("a", "%b%", "b", "X")));
    }

    @Test
    void literalsAreKeptSeparateFromReplacements() {
        TestLog.log("PlaceholderHelper: literals are kept separate from replacements");
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("trusted", "1");
        helper.addLiteral("typed", "2");

        assertEquals(Map.of("trusted", "1"), helper.getReplace());
        assertEquals(Map.of("typed", "2"), helper.getLiterals());
        assertNull(helper.getReplace().get("typed"));
    }
}
