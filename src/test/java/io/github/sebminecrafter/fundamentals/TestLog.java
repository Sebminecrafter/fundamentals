package io.github.sebminecrafter.fundamentals;

/**
 * Logging for the tests, so the test output shows which test was running when something is printed or fails.
 */
public final class TestLog {
    private TestLog() {
    }

    /**
     * Logs that a test is running. Call it at the start of every test.
     *
     * @param test what is being tested, like {@code "Logging: rotates a large file"}
     */
    public static void log(String test) {
        System.out.println("Running test: '" + test + "'");
    }
}
