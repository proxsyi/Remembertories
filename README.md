# <img src="src/main/resources/assets/remembertories/icon.png" alt="" width="48" align="absmiddle"> Remembertories

Save inventory layouts, automatically sort items, and protect preferred or locked slots. Fully client-side.

**Default sort key: B** (rebind it in Minecraft Controls). Press it in or out of your inventory to sort. Background sorting is off by default for new installs.

## Setup

Requires [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Download the version for Minecraft **26.2** or **26.3** from [GitHub Releases](https://github.com/proxsyi/Remembertories/releases).
2. Place the JAR in your Minecraft `mods` folder.
3. Open your inventory and use Remembertories' controls.

[Mod Menu](https://modrinth.com/mod/modmenu) is supported but optional. The quick settings gear at the top left of your inventory opens the settings screen, even without Mod Menu.

## How to use

Open your player inventory to access Remembertories.

| Control | Action |
| --- | --- |
| **New Profile** | Arrange your items, choose New Profile, enter a name, then Save. |
| **Save Profile** | Update the selected profile with your current inventory and name. |
| **Prefer** | Select a destination slot, choose up to four items or item types in priority order, then click Done. Right-click a preferred slot to clear it. |
| **Lock** | Select slots to lock or unlock, then click Done. Red slots cannot be moved into or out of by the sorter. |
| **+ / −** | Expand or collapse the extra inventory panels. Core controls remain visible. |
| **Saves** | Browse, rename, delete or reorder saved inventories, preview them, and enable sorting for each. |
| **Kit** | Auto matches your closest saved kit. Select a kit manually in Saves; click the selected kit again to return to Auto. |
| **‹ / ›** | Browse saved layouts in Saves, or cycle active kits with the manual inventory arrows. |
| **Preview** | Show the saved layout without changing your actual items. Click Stop or an inventory slot to exit. |
| **Rules** | Add, edit, prioritize or delete preferred-item rules and set item-presence conditions. |
| **B** | Sort now, in or out of the inventory; rebind in Minecraft Controls. |
| **Settings** | Open the gear or Mod Menu to adjust background sorting, delay range, visible sorting, profiles and display settings. |
| **Scope** | Switch between global saves and the current world or server’s own saves. |

Auto-drop is **off by default**. Enable it only when you want items outside your saved loadouts dropped.

I've added support for modded items, but results may vary depending on the mod, especially mods that change inventory behavior. Remembertories uses normal inventory actions; server restrictions still apply.

## Features

<details>
<summary><strong>Saved inventories & smart kit matching</strong></summary>

Save multiple inventory layouts, name them, and arrange their priority. Auto selects the closest enabled kit to your current inventory; near ties follow your priority order. Select a kit manually whenever you want.

![Saved adventure kit and preferred rules](docs/screenshots/inventory.png)

</details>

<details>
<summary><strong>Inventory previews</strong></summary>

Preview any saved layout with gently pulsing, full-color item icons. Outside preview, faint icons show where remembered items belong without hiding your actual inventory.

![Saved adventure layout preview](docs/screenshots/preview.png)

</details>

<details>
<summary><strong>Preferred & locked slots</strong></summary>

Choose up to four preferred items or item categories for a slot. Add optional item-presence conditions, and lock slots to prevent automatic movement into or out of them. Manual changes take priority.

Collapse the extra panels to keep only the core inventory controls and manual kit arrows.

![Compact inventory with a gold preferred offhand and red locked hotbar slot](docs/screenshots/compact.png)

</details>

<details>
<summary><strong>Automatic sorting</strong></summary>

Press B to sort. Enable background sorting to return items to their remembered slots as you collect or use them. Choose Instant, Delayed (editable minimum and maximum delay in game ticks), or Auto. Visible sorting opens your normal inventory, moves the cursor between slots, uses non-dropping swaps with the configured delay, and closes the inventory once complete. Move the mouse or press a key to interrupt it. Server restrictions still apply. Type sorting matches compatible food, weapons, tools and armor using material and enchantment ranking.

![Sorting options in Mod Menu](docs/screenshots/mod-menu-sorting.png)

</details>

<details>
<summary><strong>Display settings</strong></summary>

Choose whether settings appear in the inventory or only in Mod Menu. Toggle ghost items and preferred-slot hover hints.

![Display options in Mod Menu](docs/screenshots/mod-menu-display.png)

</details>

<details>
<summary><strong>Profiles & auto-drop</strong></summary>

Use global saves or separate saved profiles for each world or server. New scopes start with no saved profiles. Optionally enable auto-drop for items outside your enabled saved inventories. Auto-drop is off by default.

![Profile and auto-drop settings in Mod Menu](docs/screenshots/mod-menu-profiles.png)

</details>

## License

[MIT](LICENSE).

## Credits

Created by [@proxsyi](https://github.com/proxsyi).

[Source code](https://github.com/proxsyi/Remembertories)
