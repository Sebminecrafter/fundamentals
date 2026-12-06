# TPA, Homes, and Warps

TPA, home, and warp behavior is configured by separate sections.

## TPA

| Key                | Default                                | Purpose                                  |
|--------------------|----------------------------------------|------------------------------------------|
| `tpa.delay`        | {{ config_value("tpa.delay") }}        | Countdown before teleporting, in seconds |
| `tpa.cooldown`     | {{ config_value("tpa.cooldown") }}     | Per-player cooldown, in seconds          |
| `tpa.expiresafter` | {{ config_value("tpa.expiresafter") }} | Request lifetime in ticks (30 seconds)   |

Set a delay or cooldown to `0` to remove that wait.

{{ config_snippet("tpa", 2, 8) }}

## Homes

| Key             | Default                             | Purpose                      |
|-----------------|-------------------------------------|------------------------------|
| `home.delay`    | {{ config_value("home.delay") }}    | Countdown before teleporting |
| `home.cooldown` | {{ config_value("home.cooldown") }} | Per-player cooldown          |
| `home.max`      | {{ config_value("home.max") }}      | Maximum homes per player     |

Each command toggle is controlled by `enabled.cmds.home`.

{{ config_snippet("home", 2, 8) }}

## Warps

| Key             | Default                             | Purpose                                     |
|-----------------|-------------------------------------|---------------------------------------------|
| `warp.delay`    | {{ config_value("warp.delay") }}    | Countdown before teleporting                |
| `warp.cooldown` | {{ config_value("warp.cooldown") }} | Per-player cooldown                         |
| `warp.max`      | {{ config_value("warp.max") }}      | Maximum warps per player; `-1` is unlimited |

Only players with `fundamentals.staff.setwarp` can create warps.

{{ config_snippet("warp", 2, 8) }}

See [Commands](../commands/) and [Permissions](../permissions/) for the related commands and permissions.
