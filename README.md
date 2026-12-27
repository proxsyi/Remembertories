# Remembertories

<img src="src/main/resources/assets/remembertories/icon.png" alt="Remembertories icon" width="64">

Save inventory layouts, automatically sort items, and protect preferred or locked slots. Fully client-side.

## Setup

Requires [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Download the version for Minecraft **26.2** or **26.3** from [GitHub Releases](https://github.com/proxsyi/Remembertories/releases).
2. Place the JAR in your Minecraft `mods` folder.
3. Open your inventory and use Remembertories' controls.

[Mod Menu](https://modrinth.com/mod/modmenu) is supported but optional. Settings appear there by default when installed; you can enable them in the inventory from the Display tab. Without Mod Menu, settings remain accessible in your inventory.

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

Items return to their remembered slots as you collect or use them. Choose instant or delayed sorting, or let Auto adapt. Type sorting matches compatible food, weapons, tools and armor, using material and enchantment ranking.

![Sorting options in Mod Menu](docs/screenshots/mod-menu-sorting.png)

</details>

<details>
<summary><strong>Display settings</strong></summary>

Choose whether settings appear in the inventory or only in Mod Menu. Toggle ghost items and preferred-slot hover hints.

![Display options in Mod Menu](docs/screenshots/mod-menu-display.png)

</details>

<details>
<summary><strong>Profiles & auto-drop</strong></summary>

Use global preferences or separate settings for each world or server. Optionally enable auto-drop for items outside your enabled saved inventories. Auto-drop is off by default.

![Profile and auto-drop settings in Mod Menu](docs/screenshots/mod-menu-profiles.png)

</details>

## How to use

| Control | Action |
| --- | --- |
| **Save** | Remember your current inventory. |
| **‹ / ›** | Cycle saved layouts in manual kit mode. Use Preview to see full-color, gently pulsing saved items. |
| **B** | Sort now, in or out of the inventory. Rebind in Minecraft Controls. |
| **Prefer** | Choose a slot, then up to four preferred items. |
| **Lock** | Toggle slots that sorting must leave untouched. |
| **Saves / Rules** | Manage remembered layouts, priority, and conditional preferred-item rules. |
| **Settings** | Adjust sorting speed, profiles, auto-drop, type sorting and hover hints in the inventory or Mod Menu. |
| **+ / −** | Show or hide the extra settings and layout panels; core controls remain visible. |

Remembertories uses normal inventory actions. Server restrictions still apply. Modded items are matched using registry IDs and item data; compatibility can vary with mods that change the inventory itself.

## License

[MIT](LICENSE).

## Credits

Created by [@proxsyi](https://github.com/proxsyi).

[Source code](https://github.com/proxsyi/Remembertories)
