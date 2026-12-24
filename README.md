<div align="center">

# Refiller

[![Build](https://img.shields.io/github/actions/workflow/status/alazso/refiller/ci.yml?branch=main&logo=github&style=for-the-badge&label=Build)](https://github.com/alazso/refiller/actions/workflows/ci.yml)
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
  "showButtons": true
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
  "allowEmptyContainerDeposit": true
}
```

Values outside their range are clamped and logged. A `refiller.json` from Refiller 0.6 or earlier is
copied to `refiller.json.v1.bak` and migrated: `allowEmptyDeposit` becomes `depositPolicy` and
`sortHighlightedItem` becomes `sortScope`. A file that is not valid JSON is copied to
`refiller.json.invalid` and the defaults are used until you fix or delete it.

## Requirements

| | |
| --- | --- |
| Loader | Fabric Loader 0.19.5 or newer, with Fabric API |
| Minecraft | 26.3 or 26.4.1, each with its own jar |
| Java | 25 |

Install Refiller on the client and on the server. On a server without Refiller the buttons are
greyed out and QuickStack and sorting do nothing. Mod Menu and Cloth Config are optional and add the
in-game settings screen.

## Found a bug? Have an idea?

Open an issue on [GitHub](https://github.com/alazso/refiller/issues) or ask on
[Discord](https://discord.gg/m3AKQfrMS5).

<div align="center">

Released under the [MIT License](LICENSE).

</div>
