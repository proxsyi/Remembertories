# Remembertories

<img src="src/main/resources/assets/remembertories/icon.png" alt="Remembertories icon" width="64">

Remember your inventory layouts and let your items find their way back to the right slots. Built for Minecraft Fabric, entirely client-side.

## Features

- **Saved inventories** — Save multiple layouts, arrange their priority, and preview them with ghost item icons.
- **Automatic sorting** — Items return to remembered slots as you collect them. Choose instant or delayed sorting.
- **Preferred slots** — Choose a slot, then up to four preferred items or item categories in priority order. Hover the slot to see a larger preview. Right-click a slot or its hover icon to remove preferences. Optional item-presence conditions.
- **Locked slots** — Protect any slot from automatic moves, even temporary swaps.
- **Manual control** — Your own inventory changes take priority over automatic sorting.
- **Auto-drop** — Optionally drop items outside enabled saved inventories. Off by default.
- **Profiles** — Use global preferences or separate settings for each world or server.
- **Smart kit matching** — Auto selects the closest enabled saved inventory; near ties follow your priority order. Select a kit manually any time.
- **Type sorting** — Match food, weapons, tools and armor by category, with material and enchantment ranking. Enabled by default in saved hotbar, armor and offhand slots.

## Setup

Requires [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Download the version for Minecraft **26.2** or **26.3** from [GitHub Releases](https://github.com/proxsyi/Remembertories/releases).
2. Place the JAR in your Minecraft `mods` folder.
3. Open your inventory and use Remembertories' controls.

[Mod Menu](https://modrinth.com/mod/modmenu) is supported but optional. Settings appear there by default when installed; you can enable them in the inventory from the Display tab. Without Mod Menu, settings remain accessible in your inventory.

## Screenshots

**Saved inventories and preferred rules**

![Expanded inventory with saved kits, preferred rules and locked slots](docs/screenshots/inventory.png)

**Saved layout preview**

![Full-color saved inventory preview](docs/screenshots/preview.png)

**Compact inventory controls**

![Collapsed controls with manual kit arrows on either side](docs/screenshots/compact.png)

**Mod Menu settings**

| Sorting | Display | Profiles & Drop |
| --- | --- | --- |
| ![Sorting tab](docs/screenshots/mod-menu-sorting.png) | ![Display tab](docs/screenshots/mod-menu-display.png) | ![Profiles and Drop tab](docs/screenshots/mod-menu-profiles.png) |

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
