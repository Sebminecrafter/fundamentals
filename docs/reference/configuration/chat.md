# Chat Configuration

Chat features and filtering are configured under `enabled.chat`.

{{ config_snippet("enabled.chat", 1, 12) }}

| Key                 | Default                                              | Purpose                                                   |
|---------------------|------------------------------------------------------|-----------------------------------------------------------|
| `globalchat`        | {{ config_value("enabled.chat.globalchat") }}        | Enables Fundamentals global chat handling                 |
| `customjl`          | {{ config_value("enabled.chat.customjl") }}          | Enables custom join/leave messages                        |
| `customdeaths`      | {{ config_value("enabled.chat.customdeaths") }}      | Enables custom death messages                             |
| `motd`              | {{ config_value("enabled.chat.motd") }}              | Enables the join MOTD (message of the day)                |
| `allowlinks`        | {{ config_value("enabled.chat.allowlinks") }}        | Allows messages matching a URL pattern                    |
| `colors`            | {{ config_value("enabled.chat.colors") }}            | Enables automatic MiniMessage and legacy color formatting |
| `needpermforcolors` | {{ config_value("enabled.chat.needpermforcolors") }} | Whether to require a permission to use colors in chat     |
| `filters`           | see below                                            | Named regexes used to block disallowed language           |

When `needpermforcolors` is `true`, players need `fundamentals.player.chat.colors` to use colors.
See [Permissions](../permissions/) for the complete permission reference.

## Chat filters

`filters` is a list of separate regexes, each with a name of your choice. A message in chat or
in a private message is blocked if any filter matches anywhere in it, ignoring case.
Filters are checked in the order they are in the file.

- Add your own filter by adding a new name with a regex under `filters`.
- Remove a filter, or set it to `""`, to turn it off.
- A filter that is not a valid regex is skipped, and an error is logged.

The default filters are `profanity`, `slurs` and `sexual`. They block strong language and
common disguises of it, like `f*ck` or `$h1t`, but not mild words like `damn`, `hell` or `crap`.
To block those too, you could add a filter like:

```yaml
filters:
  mild: "(?<![a-z])(?:damn|hell|crap)(?![a-z])"
```

!!! warning "Edit regular expressions carefully"
    Each filter is a Java regex embedded in the YAML.
    Be careful when changing them as YAML requires extra escaping.
    The default filters are intentionally complex.

Custom chat, join, leave, and death text is configured in [lang.yml](../language/).
