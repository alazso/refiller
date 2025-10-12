# Refiller - Configuration Guide

## In-Game Configuration (Mod Menu + Cloth Config)

If you have **Mod Menu** and **Cloth Config** installed, you can configure Refiller directly in-game!

### How to Access:
1. Open Minecraft main menu or pause menu
2. Click **"Mods"** button (from Mod Menu)
3. Find **"Refiller"** in the mod list
4. Click the **config icon** (⚙️) or **"Configure"** button
5. Adjust settings and click **"Done"** to save

---

## Configuration Categories

### 📋 General Settings

#### **Enable Mod**
- **Default:** ON
- **Description:** Master toggle for all Refiller functionality
- **Tooltip:** Disable to turn off all QuickStack features without uninstalling

---

### ⚙️ Behavior

#### **Horizontal Range**
- **Type:** Slider (1-16 blocks)
- **Default:** 6 blocks
- **Description:** How far horizontally (X/Z axis) to search for containers
- **Tooltip:** Controls the search radius around the player
- **Example:** 
  - 6 blocks = searches in a 13×13 area (6 in each direction + player)
  - 16 blocks = searches in a 33×33 area

#### **Vertical Range**
- **Type:** Slider (1-8 blocks)
- **Default:** 3 blocks
- **Description:** How far vertically (Y axis) to search for containers
- **Tooltip:** Controls how many blocks up/down to search
- **Example:**
  - 3 blocks = searches 3 up and 3 down (7 total layers)
  - 8 blocks = searches 8 up and 8 down (17 total layers)

#### **Ignore Hotbar**
- **Type:** Toggle (ON/OFF)
- **Default:** ON (Recommended)
- **Description:** If enabled, items in hotbar slots (1-9) won't be moved
- **Tooltip:** Keeps your tools and quick-access items safe
- **Use Cases:**
  - **ON:** Protect tools, weapons, food in hotbar
  - **OFF:** Move everything including hotbar items

#### **Allow Empty Deposit**
- **Type:** Toggle (ON/OFF)
- **Default:** OFF (Recommended)
- **Description:** Whether items can be deposited into empty containers
- **Tooltip:** 
  - If **OFF:** Only deposits items into containers already containing that item
  - If **ON:** Will deposit into any nearby empty container
- **Recommended:** OFF - prevents clutter and maintains organization
- **Use Cases:**
  - **OFF:** Organized storage (items only go where they belong)
  - **ON:** Quick dumping into any available chest

---

### 🎨 Feedback & UX

#### **Play Sound**
- **Type:** Toggle (ON/OFF)
- **Default:** ON
- **Description:** Play a chest close sound when items are successfully transferred
- **Tooltip:** Audio feedback for successful QuickStack

#### **Show Message**
- **Type:** Toggle (ON/OFF)
- **Default:** ON
- **Description:** Display an action bar message showing results
- **Tooltip:** Shows how many containers items were moved into
- **Example:** "QuickStack: moved into 3 container(s)."

---

## Manual Configuration (JSON File)

If you don't have Mod Menu/Cloth Config, or prefer manual editing:

**File Location:** `./config/refiller.json`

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

### Field Descriptions:

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `enabled` | boolean | `true` | Master toggle for mod functionality |
| `range` | integer (1-16) | `6` | Horizontal search radius (X/Z) |
| `rangeY` | integer (1-8) | `3` | Vertical search radius (Y) |
| `ignoreHotbar` | boolean | `true` | Don't move items from hotbar slots 1-9 |
| `allowEmptyDeposit` | boolean | `false` | Allow depositing into empty containers |
| `playSound` | boolean | `true` | Play sound on successful transfer |
| `showToast` | boolean | `true` | Show action bar message with results |
| `fallbackOpenContainerOnly` | boolean | `true` | *(Reserved for future use)* |

### How to Edit:
1. Navigate to your Minecraft folder
2. Open `config/refiller.json` in any text editor
3. Modify values (keep the format valid JSON!)
4. Save the file
5. Restart Minecraft or reload config (if applicable)

---

## Recommended Configurations

### 🎯 **Organized Storage** (Default)
```json
{
  "enabled": true,
  "range": 6,
  "rangeY": 3,
  "ignoreHotbar": true,
  "allowEmptyDeposit": false,
  "playSound": true,
  "showToast": true
}
```
**Use:** Maintains organized storage. Items only go where they already exist.

---

### 🚀 **Quick Dumping**
```json
{
  "enabled": true,
  "range": 8,
  "rangeY": 4,
  "ignoreHotbar": true,
  "allowEmptyDeposit": true,
  "playSound": true,
  "showToast": true
}
```
**Use:** Fast inventory clearing. Items go into any available chest.

---

### 🎮 **Hardcore Mode** (Everything Moves)
```json
{
  "enabled": true,
  "range": 6,
  "rangeY": 3,
  "ignoreHotbar": false,
  "allowEmptyDeposit": false,
  "playSound": true,
  "showToast": true
}
```
**Use:** Move EVERYTHING including hotbar. Be careful!

---

### 🔇 **Silent Mode**
```json
{
  "enabled": true,
  "range": 6,
  "rangeY": 3,
  "ignoreHotbar": true,
  "allowEmptyDeposit": false,
  "playSound": false,
  "showToast": false
}
```
**Use:** No audio or visual feedback. Minimalist experience.

---

## Translations

The mod is fully translated to English (`en_us`). To add your own language:

1. Create `src/main/resources/assets/refiller/lang/[your_locale].json`
2. Copy the structure from `en_us.json`
3. Translate all text strings
4. Example locales: `fr_fr`, `de_de`, `es_es`, `ja_jp`, etc.

**Translation keys available:**
- `key.refiller.quickstack` - Keybind name
- `category.refiller` - Keybind category
- `text.config.refiller.title` - Config screen title
- `text.config.refiller.category.*` - Category names
- `text.config.refiller.*` - All option names
- `text.config.refiller.*.tooltip` - All tooltips

---

## Tips & Tricks

### 💡 **Tip 1: Multi-Floor Storage**
Increase `rangeY` to 5-8 if you have multi-level storage systems.

### 💡 **Tip 2: Hotbar Protection**
Always keep `ignoreHotbar: true` unless you want to risk moving your tools!

### 💡 **Tip 3: Organized vs. Fast**
- **Organized:** `allowEmptyDeposit: false` - items stay organized
- **Fast:** `allowEmptyDeposit: true` - dump everything quickly

### 💡 **Tip 4: Range Testing**
Start with small ranges (4-6) and increase only if needed. Larger ranges check more blocks = slight performance impact.

### 💡 **Tip 5: Server Compatibility**
On servers, the config is loaded from your local file. Server admins can't override your settings.

---

## Troubleshooting Config

### Config not saving?
1. Check file permissions on `config/refiller.json`
2. Ensure valid JSON syntax (no trailing commas!)
3. Check console for errors

### Changes not applying?
1. Restart Minecraft after manual JSON edits
2. In-game Mod Menu changes apply immediately

### Default values keep resetting?
1. The config file might be locked or read-only
2. Check `config/refiller.json` exists and is writable

---

## Future Config Options (Planned)

These options are reserved for future updates:

- **Item Whitelist/Blacklist** - Filter which items can be transferred
- **Container Type Filter** - Choose which container types to use
- **Compact Inventory** - Auto-sort and compact after transfer
- **Custom Keybinds** - Additional hotkeys for specific actions
- **Per-World Configs** - Different settings for different worlds

Stay tuned! 🎉

