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

None currently in development

### Privileged Commands

- [ ] `/fart`

### Staff features/commands

- [ ] `/tempban <player> <time> [reason]` to temporarily ban player
- [ ] `/tempmute <player> <time>` to temporarily mute a player
- [ ] `/fakeleave` and `/fakejoin`

### General features

- [ ] `/afk` + AFK detection -
  marks players as AFK, configurable time, option to announce AFK, etc.
- [X] Nicknames (`/nick`, `/realname`, etc.)
- [ ] Better target selectors (`@a`, `@s`, `x y z`, `~ ~ ~`, etc.)
- [ ] Teams (`/faction`(s) or `/group`(s))
- [ ] Global messages on timer
- [ ] Offline invsee/ecsee (hard to implement because of nbt data storage)
- [ ] Vanish should hide player from tab-complete
- [ ] Option to hide `/plugins`

### Feedback wanted

I would like feedback on these features, whether they should be added or not, etc.

- [ ] Auto emojis in chat? (like ":smile:")
- [ ] Simple custom commands system
- [ ] Mail commands + system
- [ ] `/trade` to trade between players
- [ ] Kits?
- [ ] Custom content (RP)?
- [ ] Bot detector?
- [ ] Quests/tracks?
- [ ] Locking crafting recipes?

## Known Bugs (latest dev build)

Please submit bugs via the
[Issues tab](https://github.com/Sebminecrafter/Fundamentals/issues)
on GitHub

- Interacting with workstations accessed via commands is slightly buggy,
  items may disappear when shift-clicked or gui is closed
- `/serverstat`'s TPS only works on Paper-based servers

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
