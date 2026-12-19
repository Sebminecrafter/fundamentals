package io.github.sebminecrafter.fundamentals.Chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/// A set of named regex filters for chat.
/// A message is blocked if any filter matches anywhere in it.
/// Immutable, so it can also be read from the chat thread.
///
public final class ChatFilter {
    /// List of the filters
    private final List<Filter> filters;

    /// Creates a new {@code ChatFilter} instance with the given filters
    ///
    /// @param filters A {@link List} of {@link Filter} to match against
    ///
    private ChatFilter(List<Filter> filters) {
        this.filters = filters;
    }

    /// Compiles the filters. Blank regexes are skipped, they are how a filter is
    /// turned off.
    ///
    /// @param regexes   name of each filter to its regex, in the order they are
    ///                  checked
    /// @param onInvalid called with the name and the description of the error for
    ///                  every regex that
    ///                  can't be compiled, that filter is skipped
    /// @return A compiled {@code ChatFilter}
    ///
    public static ChatFilter compile(Map<String, String> regexes, BiConsumer<String, String> onInvalid) {
        List<Filter> compiled = new ArrayList<>();
        for (Map.Entry<String, String> entry : regexes.entrySet()) {
            String regex = entry.getValue();
            if (regex == null || regex.isBlank())
                continue;
            try {
                compiled.add(new Filter(entry.getKey(),
                        Pattern.compile(regex, Pattern.CASE_INSENSITIVE + Pattern.UNICODE_CASE)));
            } catch (PatternSyntaxException e) {
                onInvalid.accept(entry.getKey(), e.getDescription());
            }
        }
        return new ChatFilter(List.copyOf(compiled));
    }

    /// Find the first filter that matches a message
    ///
    /// @param message The message to (possibly) match
    /// @return The name of the first filter that matches `message`, or `null` if
    ///         none do
    ///
    public String firstMatch(String message) {
        for (Filter filter : filters) {
            if (filter.pattern().matcher(message).find())
                return filter.name();
        }
        return null;
    }

    /// Check if the filters empty
    ///
    /// @return whether there are no filters that can match anything
    ///
    public boolean isEmpty() {
        return filters.isEmpty();
    }

    /// Filter record to store a name-pattern pair
    ///
    /// @param name    The name of the filter
    /// @param pattern The pattern to match against
    ///
    private record Filter(String name, Pattern pattern) {
    }
}
