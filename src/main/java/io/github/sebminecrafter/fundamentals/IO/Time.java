package io.github.sebminecrafter.fundamentals.IO;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

import static io.github.sebminecrafter.fundamentals.Main.config;

/// Formats a date using an explicit or configured pattern.
public class Time {
    /// Date represented by this instance.
    private final Date date;
    /// Formatter configured for this instance's date.
    private final DateFormat formatter;

    /// Creates a formatter for a date and pattern.
    ///
    /// @param date    the date to format
    /// @param pattern the date format pattern
    public Time(Date date, String pattern) {
        this.date = date;
        this.formatter = new SimpleDateFormat(pattern);
    }

    /// Creates a formatter for a date using the configured time pattern.
    ///
    /// @param date the date to format
    public Time(Date date) {
        this(date, config.getString("time-format"));
    }

    /// Creates a formatter for the current time using a pattern.
    ///
    /// @param pattern the date format pattern
    public Time(String pattern) {
        this(new Date(), pattern);
    }

    /// Creates a formatter for the current time using the configured pattern.
    public Time() {
        this(new Date(), config.getString("time-format"));
    }

    /// Formats the date represented by this instance.
    ///
    /// @return the formatted date
    @Override
    public String toString() {
        return formatter.format(date);
    }

    /// Gets the current time in the configured format.
    ///
    /// @return the formatted current time
    public static String now() {
        return new Time().toString();
    }
}
