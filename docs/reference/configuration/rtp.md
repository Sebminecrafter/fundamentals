# Random Teleport

The `rtp` section controls `/rtp` safety limits and destination selection.

{{ config_snippet("rtp", 3, 20) }}

| Key            | Default                                | Purpose                                              |
|----------------|----------------------------------------|------------------------------------------------------|
| `delay`        | {{ config_value("rtp.delay") }}        | Countdown before teleporting, in seconds             |
| `cooldown`     | {{ config_value("rtp.cooldown") }}     | Per-player cooldown, in seconds                      |
| `no-go`        | {{ config_value("rtp.no-go") }}        | Minimum distance away from the center                |
| `max`          | {{ config_value("rtp.max") }}          | Maximum destination distance (`-1` for world border) |
| `worlds`       | {{ config_value("rtp.worlds") }}       | Worlds allowed for players to random teleport        |
| `allow-others` | {{ config_value("rtp.allow-others") }} | Allows `/rtp` with a world argument                  |
| `max-attempts` | {{ config_value("rtp.max-attempts") }} | Maximum locations searched before stopping           |

The center is `0, 0`, or the world border's center when `max` is `-1`. `max` must be larger than `no-go`,
otherwise `/rtp` logs a warning and tells the player that no safe destination was found.
Destinations outside the world border are never used, and are never loaded while searching.

Enable or disable `/rtp` with `enabled.cmds.rtp`.
World names use Minecraft resource locations such as `minecraft:overworld`.
