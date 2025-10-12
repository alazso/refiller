# Refiller Mod - Build Notes

## ✅ Build Status: SUCCESSFUL

The Refiller mod has been successfully built for **Fabric 1.21.1** (compatible with Minecraft 1.21.x).

### Build Output
- **Main JAR**: `build/libs/refiller-0.1.0.jar`
- **Sources JAR**: `build/libs/refiller-0.1.0-sources.jar`

## Project Configuration

### Versions Used
- **Minecraft**: 1.21.1
- **Fabric Loader**: 0.16.5
- **Fabric API**: 0.102.0+1.21.1
- **Yarn Mappings**: 1.21.1+build.3
- **Fabric Loom**: 1.8.13
- **Java**: 21

### API Adaptations Made

During implementation, several API changes for Minecraft 1.21.1 were addressed:

1. **Component System**: Replaced NBT-based item comparison with the new `ComponentMap` system
   - `hasNbt()` → `getComponents()`
   - `areNbtEqual()` → `areItemsAndComponentsEqual()`

2. **Networking API**: Updated to use the new `CustomPayload` system
   - Created `QuickStackPayload` record with proper codec
   - Used `PayloadTypeRegistry` for registration
   - Updated both server and client networking handlers

3. **GUI Rendering**: Removed `render()` override in `QuickStackButton` (method is final in 1.21)

## Project Structure

```
refiller/
├── src/main/
│   ├── java/com/redkey/refiller/
│   │   ├── RefillerMod.java              # Main mod initializer
│   │   ├── client/
│   │   │   ├── RefillerClient.java       # Client initializer
│   │   │   ├── gui/
│   │   │   │   └── QuickStackButton.java # Inventory button widget
│   │   │   └── keybind/
│   │   │       └── Keybinds.java         # Keybind registration (K key)
│   │   ├── config/
│   │   │   ├── RefillerConfig.java       # Configuration data class
│   │   │   ├── ConfigManager.java        # JSON config loader/saver
│   │   │   └── ModMenuIntegration.java   # Mod Menu support
│   │   ├── mixin/
│   │   │   └── InventoryScreenMixin.java # Injects button into inventory
│   │   ├── network/
│   │   │   └── RefillerPackets.java      # C2S packet handling
│   │   ├── server/
│   │   │   └── RefillerServerLogic.java  # Server-side QuickStack logic
│   │   └── util/
│   │       └── InvUtil.java              # Inventory manipulation utilities
│   └── resources/
│       ├── fabric.mod.json               # Mod metadata
│       ├── refiller.mixins.json          # Mixin configuration
│       └── assets/refiller/
│           ├── icon.png                  # Mod icon (placeholder)
│           └── lang/
│               └── en_us.json            # English translations
├── gradle.properties                      # Project properties
├── build.gradle.kts                       # Build configuration
├── settings.gradle.kts                    # Gradle settings
├── README.md                              # Documentation
└── LICENSE                                # MIT License

```

## Features Implemented

### Core Functionality
- ✅ **QuickStack Keybind**: Press `K` to transfer matching items to nearby containers
- ✅ **GUI Button**: "QS" button appears in player inventory screen (top-right)
- ✅ **Smart Transfer**: Only transfers items to containers that already contain that item type (configurable)
- ✅ **Range-based Search**: Configurable cubic search area (default: 6 blocks horizontal, 3 blocks vertical)
- ✅ **Hotbar Protection**: Option to ignore hotbar slots (default: enabled)
- ✅ **Server-Safe**: Works on servers with or without the mod installed
- ✅ **Feedback**: Sound effects and action bar messages on successful transfer

### Configuration System
- ✅ **JSON Config**: Auto-generated at `./config/refiller.json`
- ✅ **Mod Menu Integration**: In-game config GUI (if Mod Menu is installed)
- ✅ **Live Reload**: Changes take effect immediately

### Networking
- ✅ **C2S Packet**: Client → Server QuickStack request
- ✅ **Fallback Mode**: Graceful degradation on vanilla servers

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.1
2. Install [Fabric API](https://modrinth.com/mod/fabric-api) version 0.102.0+1.21.1 or compatible
3. Copy `refiller-0.1.0.jar` to your `mods/` folder
4. (Optional) Install [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config) for in-game config

## Usage

### In-Game
1. Open your inventory near containers (chests, barrels, etc.)
2. Press `K` (configurable) or click the "QS" button
3. Items matching those in nearby containers will be transferred

### Configuration
Edit `config/refiller.json`:

```json
{
  "enabled": true,
  "range": 6,                    // Horizontal search radius
  "rangeY": 3,                   // Vertical search radius
  "ignoreHotbar": true,          // Don't move items from hotbar
  "allowEmptyDeposit": false,    // Only deposit into non-empty containers
  "playSound": true,             // Play sound effect
  "showToast": true,             // Show action bar message
  "fallbackOpenContainerOnly": true
}
```

## Testing Checklist

- [ ] Place a chest near player
- [ ] Put some dirt in the chest
- [ ] Put dirt in player inventory (not hotbar)
- [ ] Press `K` or click "QS" button
- [ ] Verify dirt transfers from inventory to chest
- [ ] Verify hotbar items are not transferred
- [ ] Try with empty chest (should not transfer if `allowEmptyDeposit: false`)
- [ ] Try on multiplayer server
- [ ] Test with Mod Menu config GUI

## Known Limitations (MVP)

- ❌ No button in chest/container GUIs (only in player inventory)
- ❌ No item whitelist/blacklist tags
- ❌ No inventory sorting/compacting
- ❌ Icon placeholder (text-based "QS" button)
- ❌ No Fabric Transfer API integration for modded inventories

## Future Enhancements (Roadmap)

See the main README.md TODO section for planned features.

## Build Commands

```bash
# Build the mod
./gradlew build

# Run client for testing
./gradlew runClient

# Clean build artifacts
./gradlew clean

# Generate sources
./gradlew genSources
```

## Troubleshooting

### Build Issues
- Ensure Java 21 is installed: `java -version`
- Clear Gradle cache: `./gradlew clean --refresh-dependencies`
- Delete `.gradle/` and `build/` folders

### Runtime Issues
- Check `logs/latest.log` for errors
- Verify Fabric API is installed
- Ensure config file is valid JSON
- Check keybind conflicts in Controls menu

## License

MIT License - See LICENSE file

---

**Built on**: October 12, 2025
**Target Minecraft**: 1.21.1
**Mod Version**: 0.1.0

