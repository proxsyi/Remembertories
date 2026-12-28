# <img src="src/main/resources/assets/remembertories/icon.png" alt="" width="48" align="absmiddle"> Remembertories

Save inventory layouts, automatically sort items, and protect preferred or locked slots. Fully client-side.

**Fabric 26.2 & 26.3 • Client-side • Sort key: B** (change it in Minecraft Controls).

This README describes the latest development code. Download published builds from Releases.

[Setup](#setup) · [Quick start](#how-to-use) · [Feature guides](#features)

## Setup

Requires [Fabric Loader](https://fabricmc.net/use/) **0.20.1 or later** and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Download Remembertories from [GitHub Releases](https://github.com/proxsyi/Remembertories/releases). The new universal JAR supports Minecraft **26.2 and 26.3**. Older releases may have separate version-specific files.
2. Place the JAR in your Minecraft `mods` folder.
3. Open your inventory and use Remembertories' controls.

- [Mod Menu](https://modrinth.com/mod/modmenu) - Suggested
- [InvMove](https://modrinth.com/mod/invmove) - Suggested

The inventory gear opens Settings even without Mod Menu. InvMove allows movement while your inventory is open.

## How to use

New installs start with no saved profiles. Create your first profile from your own inventory.

1. **Arrange:** Open your inventory (**E**) and put items where you want them.
2. **Remember:** Click **+**, choose **New Profile**, enter a name, and confirm **Save**. Update an existing kit with **Save Profile**.
3. **Sort:** Press **B** in or out of your inventory. Background sorting is off by default. Enable it under **Gear → Sorting** to sort as items are picked up or used.

Click **+** in the top left to show the saved inventory panels. **−** hides the panels, not the sorter.

![Remembertories inventory controls and saved profiles](docs/screenshots/inventory.png)

| Inventory preview | Preferred and locked slots |
| --- | --- |
| ![Inventory preview](docs/screenshots/preview.png) | ![Preferred and locked slots](docs/screenshots/compact.png) |

## Features

Click a feature to open its instructions. Every guide includes an actual in-game screenshot.

<details>
<summary><strong>Saved inventories & smart kit matching</strong></summary>

- To create a saved inventory, arrange the items, click **New Profile**, enter a unique name, and confirm. Repeat for each kit. To update a saved kit with your current Inventory items, choose it and click **Save Profile**.
- Open the saved inventories panels using **+**. Use **‹ / ›** to find a saved inventory. Rename it in the name field and click **Save Profile** to update it.
- All saved inventories are available for sorting. Use **↑ / ↓** to change priority; higher priority breaks close Auto matches. Click **Delete Profile** twice to remove a saved inventory.
- Click the **Kit Selection** control to select the viewed kit. Click it again to return to **Auto**, which chooses your closest matching enabled inventory and uses priority to break close matches.

![Saved adventure kit and preferred slots](docs/screenshots/inventory.png)

</details>

<details>
<summary><strong>Inventory previews</strong></summary>

1. Open the inventory, click **+** to show saved inventories.
2. Use **‹ / ›** to find the saved inventory you want to view.
3. Click **Preview**. The pulsing full-color icons show the saved layout, not your current items. Your real items are not moved.
4. Pick up a remembered item and place it in another slot, just like normal inventory movement. Occupied slots swap the item on your cursor. Invalid slots do nothing. Complete the move to save it automatically to the profile; your live inventory stays untouched. Click **Stop** to exit the preview.

Outside preview, faint ghost icons show where remembered items belong. Toggle those in **Settings → Display → Saved Item Ghosts**.

![Saved adventure layout preview](docs/screenshots/preview.png)

</details>

<details>
<summary><strong>Preferred slots</strong></summary>

1. Place the items you want to prefer in your inventory.
2. Click **Prefer** below your inventory, then select a destination slot (for example, your offhand).
3. Click up to four item stacks in the order you want them preferred. Use the item/type control to choose an exact item or a broad category.
4. Click **Done**. Gold-highlighted slots are preferred; small icons show their accepted items. Hover the slot to see larger icons.
5. Right-click the preferred slot to clear it, or right-click a specific item in the hover panel to remove that item.

![Saved adventure kit and preferred slots](docs/screenshots/inventory.png)

</details>

<details>
<summary><strong>Locked slots</strong></summary>

1. Click **Lock** below your inventory.
2. Click or drag across the slots you want to protect. Red-highlighted slots cannot be sorted into or out of.
3. Click **Done** to save your choices.
4. To unlock a slot, click **Lock**, click or drag across the red slots again, and press **Done**.

Your manual inventory changes take priority over automatic sorting. Pressing B explicitly requests sorting again; locked slots remain protected.

![Gold preferred offhand and red locked hotbar slot](docs/screenshots/compact.png)

</details>

<details>
<summary><strong>Automatic sorting & adjustable delay</strong></summary>

- Press **B** to sort manually, even with the inventory closed. Change the key under **Options → Controls → Key Binds → Inventory**.
- With [Mod Menu](https://modrinth.com/mod/modmenu), open **Mods → Remembertories → Settings → Sorting**. Toggle **Auto Sort: ON / OFF** (off by default).
- Click **Speed** to cycle between **Instant**, **Delayed**, and **Auto** (configured delay on Multiplayer, instant in Singleplayer; delayed fallback after rejected Singleplayer actions).
- Enter the minimum and maximum delay in milliseconds (defaults: **20 ms–500 ms**). Valid edits apply automatically. Visible mode spaces pickup/place clicks; hidden mode spaces complete item moves so it never intentionally leaves items on a hidden cursor.
- Matching plans the whole inventory before moving or dropping anything. Exact saved items are reserved first, then compatible item families and Minecraft/Fabric role tags. Melee weapons are never substitutes for ranged weapons. Exact items are reserved before Auto-Drop can discard extras.
- **Visible Sort (Locked Cursor) is the default method.** Press B to open your inventory, smoothly move the cursor between slots, pick up and place items directly in their destination slots, following displaced items through their assigned slots without unrelated temporary slots, then close it only if sorting opened it. Press **B** again, close the inventory, or switch away to cancel. Movement bindings remain available to inventory-movement mods; normal vanilla inventory movement is unchanged. Cycle **Visible Sort (Locked Cursor) → Visible Sort (Mouse Cancel) → Background Sort** to yield to mouse input or sort without opening the inventory. Auto-sort on pickup remains separately off by default.
- **PvP pause:** attacking another player with a classified weapon pauses sorting for 7 seconds. Cycle **PvP Sorting Pause** in Settings → Anti-Cheat to turn it ON or OFF. The optional **Combat Timer** (on by default) shows a seven-segment countdown over the XP bar until the pause expires. Turn it off without changing the pause. The timer setting is unavailable when PvP Sorting Pause is OFF. Being attacked, hitting mobs, or swinging at air does not trigger it.
- **Block auto-totem** (Settings → Anti-Cheat, on by default) prevents background sorting from placing death-protection items in the offhand. The manual B key still works. Disabling either protection may be considered cheating under a server’s rules.
- **Type Sorting** allows compatible tagged roles when the original is unavailable; turning it off disables that fallback. Exact matches always take priority. **Combine Stacks** (on by default) consolidates compatible stacks into saved slots before moving other stacks. **Match Saved Counts** (off by default) chooses exact counts instead of full stacks.

![Sorting options in Mod Menu](docs/screenshots/mod-menu-sorting.png)

![Anti-Cheat settings](docs/screenshots/mod-menu-anti-cheat.png)

![Combat countdown over the XP bar](docs/screenshots/combat-countdown.png)

</details>

<details>
<summary><strong>Display settings</strong></summary>

Open **Mods → Remembertories → Settings → Display**. Use the gear or Mod Menu. Toggle **Saved Item Ghosts** for saved-slot backgrounds and **Preferred Item Hints** for enlarged preferred-item icons.

The inventory gear works without Mod Menu. Click **+ / −** to show or hide the extra panels.

![Display options in Mod Menu](docs/screenshots/mod-menu-display.png)

</details>

<details>
<summary><strong>World/server profiles & auto-drop</strong></summary>

- Open saved inventories with **+** while in a world or server. Click **Global saves / Local saves** to switch. Local saves stay with the current world folder or server address; global saves work everywhere. Global is the default. New local saves begin empty. Select a saved profile and click **Convert to Local profile / Convert to Global profile** to transfer it; existing names are never overwritten, and an auto-drop opt-in is not transferred.
- In **Settings → Auto-Drop**, **Global Auto-Drop: ON / OFF** sets the global default.
- For a single kit, open the saved inventories panels, select that kit with **‹ / ›**, and toggle **Profile Auto-Drop: OFF / ON** to opt in for that saved inventory when global Auto-Drop is off. Changes save immediately; no Save Profile click is needed. Auto-Drop runs during manual sorting, or automatically if Auto Sort is enabled. It discards only true surplus, using the same sorting method and delay. When both drops and moves remain, it alternates them. Locked slots are protected. Counts are always saved; older profiles without quantities safely keep full stacks until saved again.

**Auto-drop is off by default.** Enable it only when you want unwanted items physically dropped on the ground.

![Profile and auto-drop settings in Mod Menu](docs/screenshots/mod-menu-profiles.png)

</details>

Modded items and server-provided custom item data are remembered with their native icons when the required mod or resource pack is loaded. Results may vary with mods that change inventory behavior. Remembertories uses normal inventory actions; server restrictions still apply.

## License

[MIT](LICENSE).

## Credits

Created by [@proxsyi](https://github.com/proxsyi).

[Source code](https://github.com/proxsyi/Remembertories)
