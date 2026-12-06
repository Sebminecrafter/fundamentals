# Miscellaneous Settings

## Time formats

Fundamentals uses Java time patterns in commands and log output.

{{ config_snippet("log-time-format", 1, 3) }}
{{ config_snippet("time-format", 1, 3) }}

| Key               | Purpose                                                           |
|-------------------|-------------------------------------------------------------------|
| `log-time-format` | Timestamp format used in the log file (`Fundamentals.log`)        |
| `time-format`     | Human-readable date format used in commands and time placeholders |

The values follow Java `SimpleDateFormat` patterns.
For example, `MM` is the month, `dd` is the day, and `yyyy` is the four-digit year.

If `log-time-format` is missing or isn't a valid pattern, `MM/dd/yyyy HH:mm:ss` is used instead.

## Log file

Fundamentals writes what it logs to `plugins/Fundamentals/Fundamentals.log`.
When the server starts and this file is larger than 5 MB, it is renamed to `Fundamentals.log.1`
and a new file is started. The three most recent old files (`.1` to `.3`) are kept.

## Config version

{{ config_snippet("version", 1, 3) }}

The `version` key is used for plugin update tracking.
It is highly advised not to change this.

The [configuration index](../) contains links to all dedicated settings pages.
