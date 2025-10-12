# Refiller

[![release](https://img.shields.io/github/v/release/redlynxlabs/refiller?logo=github&style=for-the-badge)](https://github.com/redlynxlabs/refiller/releases)
[![BUILD](https://img.shields.io/github/actions/workflow/status/redlynxlabs/refiller/ci.yml?branch=main&logo=github&style=for-the-badge&label=BUILD)](https://github.com/redlynxlabs/refiller/actions/workflows/ci.yml)
![GitHub License](https://img.shields.io/github/license/redlynxlabs/refiller?logo=github&style=for-the-badge)

[![modrinth](https://img.shields.io/badge/-modrinth-gray?style=for-the-badge&labelColor=green&labelWidth=15&logo=appveyor&logoColor=white)](https://modrinth.com/mod/refiller)
[![curseforge](https://img.shields.io/badge/-CurseForge-gray?style=for-the-badge&logo=curseforge&labelColor=white)](https://www.curseforge.com/minecraft/mc-mods/refiller)
[![discord](https://img.shields.io/discord/1402745018682179624?label=hologram&logo=discord&logoColor=white&style=for-the-badge)](https://discord.gg/hologram)

Smart QuickStack mod for Fabric 1.21.9. Transfer matching items to nearby containers with a keybind or button.

## Features

- **Keybind (K)**: Press K to quick-stack items into nearby containers
- **GUI Button**: "QS" button in player inventory screen
- **Server-safe**: Works on servers with or without the mod installed
- **Configurable**: Range, behavior, sounds, and more via `config/refiller.json`

## Configuration

Default config location: `./config/refiller.json`

```json
{
  "enabled": true,
  "range": 6,
  "rangeY": 3,
  "ignoreHotbar": true,
  "allowEmptyDeposit": false,
  "playSound": true,
  "showToast": true,
  "fallbackOpenContainerOnly": true
}
```

### Config Options

- `enabled` - Enable/disable the mod
- `range` - Horizontal search radius (X/Z)
- `rangeY` - Vertical search radius (Y)
- `ignoreHotbar` - Don't move items from hotbar slots 1-9
- `allowEmptyDeposit` - Allow depositing into empty chests (false = only into chests already containing that item)
- `playSound` - Play chest close sound on successful transfer
- `showToast` - Show action bar message with transfer count
- `fallbackOpenContainerOnly` - On servers without the mod, limit to currently open container

## Optional Dependencies

- **Mod Menu** - Adds config button to mod list
- **Cloth Config** - Provides in-game config GUI

These are `compileOnly` dependencies, so the mod runs fine without them.

## Building

```bash
./gradlew build
```

Output: `build/libs/refiller-0.1.0.jar`

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/)
2. Install [Fabric API](https://modrinth.com/mod/fabric-api)
3. Place `refiller-0.1.0.jar` in your `mods/` folder

## License

MIT License - see LICENSE file

## TODO (Future Enhancements)

- [ ] Add chest GUI button mixins (GenericContainerScreen / ShulkerBoxScreen)
- [ ] Add whitelist/blacklist item tags
- [ ] Compact and sort inventories post-stack (optional)
- [ ] Fabric Transfer API storage wrapper (for modded inventory support)
- [ ] Custom icon texture

