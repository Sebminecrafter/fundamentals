# To-Do

## Explanation

This is not a list of features in the plugin!

These are not final, but **ideas** that are likely to be implemented.

They may or may not be added, and are probably not yet in the plugin.

Each specific category is ordered from easiest to implement to hardest to implement
(most likely to be added to least likely to be added).

### Key

|       Meaning       |    Symbol    |
|:-------------------:|:------------:|
| Already implemented | **not here** |
|         WIP         |      ☑      |
|     Not started     |      ☐      |

## Features

### Player features/commands

- [ ] `/trade` to trade between players - Feedback wanted

### Privileged Commands

None currently in development

### Staff features/commands

- [x] `/staffchat` and `/alert` for staff messaging
- [ ] `/god [player]` toggles "god mode"
- [ ] `/pausechat` to pause the chat
- [ ] `/mute <player> [time]` mute a player
- [ ] `/tempban <player> <time> [reason]` tempban player
- [ ] `/vanish` to become invisible to other players

### General features

- [x] Plugin unit tests - Currently only JUnit, need to add MockBukkit (commands/events)
- [ ] Separate regex filters for chat instead of one long one,
      also make the default regex more lenient. (shouldn't catch 'crap', 'dang', etc.)
- [ ] Commands on first join
- [ ] `/afk` + AFK detection -
  marks players as AFK, configurable time, option to announce AFK, etc.
- [ ] Nicknames (`/nick`, `/realname`, etc.)
- [ ] Kits? - Feedback wanted
- [ ] Better target selectors (`@a`, `@s`, `x y z`, `~ ~ ~`, etc.)
- [ ] Simple custom commands system - Feedback wanted
- [ ] Mail commands + system
- [ ] Teams (`/faction`(s) or `/group`(s))
- [ ] Proper offline players for invsee/ecsee (hard to implement because of nbt data storage)

## Known Bugs (latest dev build)

Please submit bugs via the
[Issues tab](https://github.com/Sebminecrafter/Fundamentals/issues)
on GitHub

- Interacting with workstations accessed via commands is slightly buggy,
  items may disappear when shift-clicked or gui is closed
- `/serverstat`'s TPS doesn't work on Spigot

### Notices

- Update Checker's download and install steps are untested (version/file logic has tests)
- Full Essentials compatibility is not guaranteed as to not replace default Minecraft commands

### Future Plans / Roadmap

> [!note]
> These are future plans, not the current state of the project.

I plan to hopefully migrate this whole project to the Paper API in the future.
I have started to notice that, first of all, I and a lot of other peoples
servers use Paper, and transitioning to Paper API is a reasonable option.
It would definitely help to reach the Folia and modern paper ecosystem.
Please note that if you are using a Bukkit/Spigot server you will always be able to use
Fundamentals, but at some point you will be stuck on some sort of "Legacy" branch.
I would appreciate any help or thoughts on this!
