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
| `disallowedregex`   | see above                                            | Regex used to block disallowed language                   |

When `needpermforcolors` is `true`, players need `fundamentals.player.chat.colors` to use colors.
See [Permissions](../permissions/) for the complete permission reference.

!!! warning "Edit regular expressions carefully"
    `disallowedregex` is Java regex embedded in the YAML.
    Be careful when changing it as YAML requires extra escaping.
    The default value is intentionally complex.

Custom chat, join, leave, and death text is configured in [lang.yml](../language/).
