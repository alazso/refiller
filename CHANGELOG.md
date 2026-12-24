# Changelog

All notable changes to Refiller are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.7.0] - 2026-12-24

### Added

- Minecraft 26.3 and 26.4.1 support, with one jar for each. Download the jar whose name ends in your
  Minecraft version. Refiller now needs Java 25 and Fabric Loader 0.19.5 or newer.
- `config/refiller-server.json` sets the limits a server applies to every request: the largest
  range, how many containers one QuickStack touches, the cooldown between requests, and whether
  empty containers may be filled. It is created on first start and read when the server starts.
- `depositPolicy` chooses between `MATCHING_ONLY` and `MATCHING_OR_EMPTY_CONTAINER`. With the
  second, items left over go into containers that were completely empty, one kind of item per
  container.
- `sortScope` chooses whether a sort gesture in a chest or shulker box screen sorts the inventory
  under the cursor (`HOVERED`) or both inventories (`BOTH`).
- `enableMiddleClickSort` turns middle-click sorting on and off separately from double-click
  sorting, and `showButtons` hides the Refiller buttons.
- The action bar reports how many items QuickStack moved into how many containers, and why a
  request was refused.
- QuickStack respects claim mods that implement Common Protection API.
- The config screen has a Sorting category and shows the range the connected server allows.
- Pseudonymous usage statistics and error reports through FastStats, which ships inside the jar. A
  client sends nothing until the FastStats screen has been answered once on the install, an answer
  shared by every FastStats mod; a dedicated server sends nothing on the start that creates
  `config/faststats/config.properties`. `"metrics": false` in `config/refiller.json` or
  `config/refiller-server.json`, the Usage metrics toggle in the config screen, or Options, Telemetry
  Data, FastStats turns it off. The README lists what is sent.
- A QuickStack or sort that fails on the server now answers with the failure message, and the
  player's open inventory is resynchronised.

### Changed

- The server now checks every request. QuickStack only reaches chests, barrels and shulker boxes in
  loaded chunks, and skips containers that are locked, blocked from opening, inside spawn
  protection, or still waiting to roll their loot.
- A double chest counts as one container for QuickStack, and both halves must be open to you.
- Category sorting groups tools, combat items, armor, food, potions and blocks. Modpacks can change
  the groups with the `refiller:sort_category/*` item tags.
- Sorting uses the sort mode you picked. Sorting an already sorted inventory changes nothing.
- Double-click and middle-click sorting only react on an empty slot with nothing on the cursor, and
  only in the player inventory, chest and shulker box screens.
- `config/refiller.json` is validated on load. Values out of range are clamped; a file from 0.6 or
  earlier is copied to `refiller.json.v1.bak` and migrated; an unreadable file is copied to
  `refiller.json.invalid`. Saves go through a temporary file.
- The QuickStack sound plays only for you.
- Refiller 0.7 does not talk to 0.6 or earlier. Update the client and the server together.

### Fixed

- A container that throws while QuickStack or sorting writes to it no longer costs the player items:
  every slot already written is put back before the failure is reported.
- QuickStack no longer takes armor or the offhand item when the hotbar is included.
- QuickStack no longer overfills slots or puts shulker boxes inside shulker boxes, and an item is
  only taken from your inventory once the container holds it.
- `allowEmptyDeposit` no longer puts unmatched items into containers that already hold other items.
- Container sorting no longer reaches furnaces, crafting tables and other screens, and no longer
  drops items when a container cannot fit the sorted stacks.
- The server no longer reads client settings. On a dedicated server, QuickStack and sorting used
  the defaults whatever the player had set.
- Mod Menu without Cloth Config no longer offers a config button that cannot open.

### Removed

- `requireModifierToScroll` and `fallbackOpenContainerOnly`, which had no effect.
- Inventory contents and coordinates are no longer written to the log.

## [0.6.1] - 2025-10-12

### Fixed

- Middle-clicking an empty slot sorts the inventory.

## [0.6.0] - 2025-10-12

### Added

- Right-click the sort button to switch sort modes, and the button shows the current mode.

## [0.5.0] - 2025-10-12

### Added

- Name and Category sort modes, and double-click and middle-click sorting.

## [0.4.0] - 2025-10-12

### Fixed

- The QuickStack message counts containers, and the keybind category has a name.

## [0.3.1] - 2025-10-12

### Added

- A small sort button in the title bar of chest and shulker box screens.

## [0.3.0] - 2025-10-11

### Added

- Inventory sorting for the player inventory and open containers.

## [0.2.0] - 2025-10-11

### Added

- The QuickStack button on chest and shulker box screens.

## [0.1.0] - 2025-10-11

### Added

- QuickStack to nearby containers with the `K` key and a button in the player inventory.

[Unreleased]: https://github.com/alazso/refiller/compare/v0.7.0...HEAD
[0.7.0]: https://github.com/alazso/refiller/releases/tag/v0.7.0
[0.6.1]: https://github.com/alazso/refiller/releases/tag/v0.6.1
[0.6.0]: https://github.com/alazso/refiller/releases/tag/v0.6.0
[0.5.0]: https://github.com/alazso/refiller/releases/tag/v0.5.0
[0.4.0]: https://github.com/alazso/refiller/releases/tag/v0.4.0
[0.3.1]: https://github.com/alazso/refiller/releases/tag/v0.3.1
[0.3.0]: https://github.com/alazso/refiller/releases/tag/v0.3.0
[0.2.0]: https://github.com/alazso/refiller/releases/tag/v0.2.0
[0.1.0]: https://github.com/alazso/refiller/releases/tag/v0.1.0
