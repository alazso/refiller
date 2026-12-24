<div align="center">

# Refiller

[![Build](https://img.shields.io/github/actions/workflow/status/alazso/refiller/ci.yml?branch=main&logo=github&style=for-the-badge&label=Build)](https://github.com/alazso/refiller/actions/workflows/ci.yml)
[![Total downloads](https://img.shields.io/endpoint?url=https%3A%2F%2Fapi.faststats.dev%2Fv0%2Fshields%2Frefiller%3Fmetric%3Ddownloads%26icon%3D1&style=for-the-badge)](https://faststats.dev/project/refiller)
[![Modrinth](https://img.shields.io/modrinth/dt/refiller?logo=modrinth&style=for-the-badge&label=Modrinth)](https://modrinth.com/mod/refiller)
[![CurseForge](https://img.shields.io/badge/CurseForge-Refiller-F16436?logo=curseforge&style=for-the-badge)](https://www.curseforge.com/minecraft/mc-mods/refiller)
![Minecraft](https://img.shields.io/badge/Fabric-26.3%20%7C%2026.4.1-DBD0B4?style=for-the-badge)
[![License](https://img.shields.io/github/license/alazso/refiller?style=for-the-badge)](LICENSE)

[![Source](https://img.shields.io/badge/Source-GitHub-181717?logo=github&style=for-the-badge)](https://github.com/alazso/refiller)
[![Discord](https://img.shields.io/badge/Support-Discord-5865F2?logo=discord&logoColor=white&style=for-the-badge)](https://discord.gg/m3AKQfrMS5)

</div>

Refiller is a Fabric mod for the return-to-base loop. Press **K** and every item you carry that
already has a home in a nearby chest, barrel or shulker box goes into it. Sort your inventory or an
open container **by name or by category** with a button, a double-click or a middle-click. The
server decides what moves, checks that you could open each container, and never loses, duplicates
or merges different items.

## At a glance

| | |
| --- | --- |
| 📦 **QuickStack** | Puts items into nearby containers that already hold the same item. |
| 🔤 **Sorting** | Sorts the player inventory or an open chest or shulker box by name or category. |
| 🛡️ **Safe moves** | Every change is planned on copies, checked to keep every item, and rolled back if a container refuses it. |
| 🔒 **Respects access** | Locked, blocked, spawn-protected and claimed containers are left alone. |
| ⚙️ **Two configs** | Players set their preferences; the server sets the limits. |

## Every feature

**QuickStack**

- Press `K` (rebind it under Controls, Refiller) or click the arrow button in the player inventory.
- Items go into chests (including trapped and copper chests), barrels and shulker boxes within the
  range you set, up to the range the server allows.
- An item only goes where the same item with the same name, enchantments and other components
  already is. Partial stacks are topped up first, then empty slots in that container.
- With `depositPolicy` set to `MATCHING_OR_EMPTY_CONTAINER`, what is left goes into containers that
  were completely empty, one kind of item per container.
- The hotbar is kept unless you turn off `ignoreHotbar`. Armor and the offhand are never moved.
- A double chest counts as one container, and both halves must be open to you.
- The action bar shows how many items moved into how many containers.

**Sorting**

- The sort button in the player inventory sorts the main inventory (never the hotbar, armor or
  offhand). The small button in the title bar of a chest or shulker box sorts that container.
- Right-click a sort button to switch between `NAME` and `CATEGORY`.
- Double-click or middle-click an empty slot with nothing on the cursor to sort. `sortScope`
  chooses whether that sorts the inventory under the cursor or both inventories.
- Category order: tools, combat, armor, food, potions, blocks, then everything else. Modpacks change
  it with the item tags `refiller:sort_category/tools`, `combat`, `armor`, `food`, `potions` and
  `blocks`.
- Partial stacks are merged first. Sorting an already sorted inventory changes nothing.
- Supported screens are the player inventory, the vanilla chest screen (chests, double chests,
  barrels, ender chests, chest minecarts and chest boats) and the shulker box screen. Furnaces,
  crafting tables, villagers, the creative inventory and modded screens are left alone.

**Safety**

- The server validates every request: the open screen, an empty cursor, the slots each item may go
  in, and how much each slot holds.
- Nearby containers are found only in chunks that are already loaded, so QuickStack never loads a
  chunk.
- A container is skipped when it is locked, has loot that has not been rolled yet, is blocked from
  opening (a block on top of a chest, an obstructed shulker box), is inside spawn protection, or a
  claim mod built on Common Protection API denies you.
- Each player has a short cooldown between requests, and the server caps how many containers one
  QuickStack touches.

## Configuration

`config/refiller.json` holds each player's preferences. Edit it in game through Mod Menu with Cloth
Config installed, or by hand while the game is closed.

```json
// config/refiller.json
{
  "schemaVersion": 2,
  "enabled": true,
  "range": 6,
  "rangeY": 3,
  "ignoreHotbar": true,
  "depositPolicy": "MATCHING_ONLY",
  "playSound": true,
  "showToast": true,
  "sortMode": "NAME",
  "sortScope": "HOVERED",
  "enableDoubleClickSort": true,
  "enableMiddleClickSort": true,
  "showButtons": true,
  "metrics": true
}
```

`config/refiller-server.json` holds the limits a server, or your singleplayer world, applies to
every request. It is read when the server starts.

```json
// config/refiller-server.json
{
  "schemaVersion": 1,
  "enabled": true,
  "maxHorizontalRange": 16,
  "maxVerticalRange": 8,
  "maxContainersPerOperation": 64,
  "requestCooldownTicks": 10,
  "maxOperationsPerTick": 8,
  "allowEmptyContainerDeposit": true,
  "metrics": true
}
```

Values outside their range are clamped and logged. A `refiller.json` from Refiller 0.6 or earlier is
copied to `refiller.json.v1.bak` and migrated: `allowEmptyDeposit` becomes `depositPolicy` and
`sortHighlightedItem` becomes `sortScope`. A file that is not valid JSON is copied to
`refiller.json.invalid` and the defaults are used until you fix or delete it.

## Metrics

Refiller sends pseudonymous usage statistics and error reports to
[FastStats](https://faststats.dev). The dashboard is public:
[faststats.dev/project/refiller](https://faststats.dev/project/refiller).

**What is sent.** A random ID, stored in `config/faststats/config.properties` and shared by every
FastStats mod on the install; the game, Refiller, Fabric Loader and Java versions; the operating
system and CPU core count; the player count and online mode; and whether it is a client or a
server. Refiller adds:

- how many QuickStack and sort requests the server handled, by result, with the items and containers
  they moved, the sort modes and targets, and the deposit policies asked for;
- how many players joined with and without Refiller;
- on a client, which gestures started QuickStack and sorting, and the settings in `refiller.json`;
- on a dedicated server, the limits in `refiller-server.json`;
- which of Mod Menu, Cloth Config and Common Protection API are installed;
- error reports for failures Refiller recovers from (a config file it cannot read or save, Common
  Protection API that cannot be called, a container that refused a change, an operation that
  failed) and for threads that crash in Refiller's code. A report carries the exception message
  and stack trace, with the game and home folders in file paths replaced, plus the values above.

Refiller's own values contain no player names, coordinates or inventory contents. The
[full list](docs/faststats-data-sources.md) names every value.

**When.** On a client, nothing is sent until the FastStats screen has been answered once on this
install. It opens at the title screen; if another FastStats mod already showed it, that answer
applies to Refiller and no new screen opens. On a dedicated server, nothing is sent on the start
that creates `config/faststats/config.properties`. After that, a report goes out about 30 seconds
after the game or server starts, every 30 minutes, and when it stops. The first report after the
screen is answered can include counts from before.

**Turning it off.** Any one of these stops it:

- **Options, Telemetry Data, FastStats**: untick the boxes and press Done. This covers every
  FastStats mod. If Telemetry Data is greyed out, which happens on offline accounts and accounts
  with telemetry turned off, use one of the files below.
- `"metrics": false` in `config/refiller.json` (on a client, also the Usage metrics toggle in the
  config screen) or in `config/refiller-server.json`. On a client either file turns it off. From
  the config screen it stops at once; turning it back on takes effect at the next start.
- `enabled=false` in `config/faststats/config.properties`, which covers every FastStats mod.

A Refiller config file that cannot be read counts as metrics off, unless its text still says
`"metrics": true`, and so does a `metrics` value other than `true` or `false`.

## Requirements

| | |
| --- | --- |
| Loader | Fabric Loader 0.19.5 or newer, with Fabric API |
| Minecraft | 26.3 or 26.4.1, each with its own jar |
| Java | 25 |

Install Refiller on the client and on the server. On a server without Refiller the buttons are
greyed out and QuickStack and sorting do nothing. FastStats ships inside the Refiller jar and shows
up as its own entry in the mod list. Mod Menu and Cloth Config are optional and add the
in-game settings screen.

## Found a bug? Have an idea?

Open an issue on [GitHub](https://github.com/alazso/refiller/issues) or ask on
[Discord](https://discord.gg/m3AKQfrMS5).

<div align="center">

Released under the [MIT License](LICENSE).

</div>
