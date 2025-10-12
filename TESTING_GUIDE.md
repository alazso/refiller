# Refiller - Testing Guide

## How to Test the Mod

### Step 1: Run the Game
```bash
.\gradlew.bat runClient
```

### Step 2: Check Initialization

**In the console output**, look for these messages:
```
[Refiller] Client initializing...
[Refiller] Config loaded
[Refiller] Keybinds registered
[Refiller] Client initialized successfully!
```

And:
```
[INFO] Refiller mod initializing (server-side)...
[INFO] Refiller mod initialized successfully!
```

### Step 3: Test the Button

1. Start a new world or join a server
2. Press **E** to open your inventory
3. **Look for the "QS" button** in the top-right corner of the inventory screen
4. Console should show:
   ```
   [Refiller] Adding QuickStack button to inventory screen
   [Refiller] Button position: x=..., y=...
   ```

### Step 4: Test QuickStack Functionality

#### Setup:
1. Place a **chest** near your player (within 6 blocks)
2. Put some **dirt** in the chest
3. Put more **dirt** in your player inventory (NOT in hotbar)

#### Test Keybind:
1. Press **K** key
2. Console should show:
   ```
   [Refiller] sendQuickStackRequest called
   [Refiller] Sending QuickStack packet to server
   [Refiller] handleQuickStack called for player: YourName
   [Refiller] Searching for containers around [x, y, z]
   [Refiller] QuickStack complete. Moved into 1 container(s)
   ```
3. **Dirt should move from inventory to chest**
4. You should **hear a chest close sound**
5. Action bar should show: **"QuickStack: moved into 1 container(s)."**

#### Test Button:
1. Put more dirt in inventory
2. Open inventory with **E**
3. Click the **"QS" button**
4. Same behavior as keybind test

### Common Issues & Solutions

#### Issue: Button doesn't appear
**Check:**
- Console shows "Adding QuickStack button" message
- Config is enabled: check `config/refiller.json` → `"enabled": true`

#### Issue: Keybind does nothing
**Check console for:**
- `[Refiller] sendQuickStackRequest called` - if missing, keybind isn't registered
- `[Refiller] Cannot send packet` - server doesn't have mod (expected in single-player)
- `[Refiller] Mod is disabled in config` - check config file

#### Issue: No items move
**Check:**
- Chest contains matching items (unless `allowEmptyDeposit: true`)
- Items are NOT in hotbar (unless `ignoreHotbar: false`)
- Chest is within range (default 6 blocks horizontal, 3 vertical)
- Console shows containers found: `"Moved into X container(s)"`

### Expected Console Output (Full Test)

```
[Refiller] Client initializing...
[Refiller] Config loaded
[Refiller] Keybinds registered
[Refiller] Client initialized successfully!
[INFO] Refiller mod initializing (server-side)...
[INFO] Refiller mod initialized successfully!

...

[Refiller] Adding QuickStack button to inventory screen
[Refiller] Button position: x=195, y=8
[Refiller] sendQuickStackRequest called
[Refiller] Sending QuickStack packet to server
[Refiller] handleQuickStack called for player: TestPlayer
[Refiller] Searching for containers around BlockPos{x=123, y=64, z=-456}
[Refiller] QuickStack complete. Moved into 1 container(s)
```

### Configuration

Edit `config/refiller.json`:

```json
{
  "enabled": true,              // Toggle mod on/off
  "range": 6,                   // Horizontal search radius
  "rangeY": 3,                  // Vertical search radius
  "ignoreHotbar": true,         // Don't move hotbar items
  "allowEmptyDeposit": false,   // Only deposit into non-empty containers
  "playSound": true,            // Play sound effect
  "showToast": true,            // Show action bar message
  "fallbackOpenContainerOnly": true
}
```

### Testing Different Scenarios

#### Test 1: Basic QuickStack
- ✅ Chest with dirt + inventory with dirt → should transfer

#### Test 2: Empty Chest (allowEmptyDeposit: false)
- ❌ Empty chest + inventory with dirt → should NOT transfer
- Change `allowEmptyDeposit` to `true` and retry → ✅ should transfer

#### Test 3: Hotbar Protection
- ❌ Dirt in hotbar slots 1-9 → should NOT move
- Dirt in slots 10+ → ✅ should move

#### Test 4: Range Test
- Chest 7 blocks away → ❌ should not detect (range=6)
- Chest 5 blocks away → ✅ should detect

#### Test 5: Multiple Chests
- Place 3 chests with dirt near player
- Put dirt in inventory
- Press K
- Message should show: "moved into 3 container(s)."

### Debug Mode

All debug logging is currently **enabled** by default. After testing, you can remove the `System.out.println` statements for production builds.

### Report Issues

If something doesn't work:
1. Copy the **full console output**
2. Note which **step failed**
3. Check `config/refiller.json` contents
4. Check `run/logs/latest.log` for additional errors

