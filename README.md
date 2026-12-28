# <img src="https://raw.githubusercontent.com/proxsyi/Remembertories/main/src/main/resources/assets/remembertories/icon.png" alt="Remembertories icon" width="48" align="absmiddle"> Remembertories

Save inventory layouts, automatically sort items, and protect preferred or locked slots on your local client (no server) for Fabric 26.2-26.3.

## Setup

Requires [Fabric Loader](https://fabricmc.net/use/) **0.20.1+** and [Fabric API](https://modrinth.com/mod/fabric-api).

1. Download Remembertories from [GitHub Releases](https://github.com/proxsyi/Remembertories/releases).
2. Place the JAR in your Minecraft `mods` folder.

- [Mod Menu](https://modrinth.com/mod/modmenu) - Suggested
- [InvMove](https://modrinth.com/mod/invmove) - Suggested

## How to use

1. **Arrange:** Open your inventory and arrange your items.
2. **Remember:** Click **+**, choose **New Profile**, name it, and press **Save**.
3. **Sort:** Press **B** in or out of your inventory to start sorting it!

Change the keybind in **Minecraft → Options → Controls → Key Binds**. Use the inventory gear to open settings.

![Remembertories inventory](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/inventory.png)

## Features

<details>
<summary><strong>Saved inventories</strong></summary>

- Click **+** to open your saved inventories. Use the arrows to switch profiles.
- Use **Save Profile** to update the selected layout, or **New Profile** to create another.
- **Kit Selection: Auto** matches your items to the closest saved profile. Select a profile manually or change its priority for close matches.

![Saved inventories](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/inventory.png)

</details>

<details>
<summary><strong>Inventory previews</strong></summary>

- Select a profile and click **Preview** to see its saved items.
- Move the preview items to edit the layout without changing your real inventory. Changes save automatically.
- Click **Stop** to exit.

![Inventory preview](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/preview.png)

</details>

<details>
<summary><strong>Preferred slots</strong></summary>

- Click **Prefer**, select a slot, then choose up to four items or item types in preference order.
- Click **Done** to save. Gold highlights mark preferred slots.
- Right-click a slot to clear its preferences, or an item in its hover panel to remove it.

![Preferred slots](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/inventory.png)

</details>

<details>
<summary><strong>Locked slots</strong></summary>

- Click **Lock**, then click or drag across slots to protect them.
- Click **Done** to save. Red slots cannot be sorted into or out of.
- Repeat to unlock slots.

![Locked slots](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/compact.png)

</details>

<details>
<summary><strong>Sorting & delay</strong></summary>

Open **Settings → Sorting**.

- **Auto Sort:** Automatically sort items as you pick them up or use them.
- **Speed:** Instant, Delayed, or Auto (instant in Singleplayer, delayed in Multiplayer).
- **Delay:** Enter your preferred minimum and maximum delay in milliseconds (20–500 by default).
- **Sorting Method:** Visible Sort moves the cursor through your inventory; Mouse Cancel lets you interrupt it; Background Sort works without opening the inventory.
- **Type Sorting:** Uses compatible item types when an exact match is unavailable.
- **Combine Stacks:** Merges compatible stacks before sorting.
- **Match Saved Counts:** Match exact saved counts or attempt to fill saved slots to a full stack.

![Sorting settings](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/mod-menu-sorting.png)

</details>

<details>
<summary><strong>Display settings</strong></summary>

Open **Settings → Display** to toggle saved item ghost icons and preferred item hints.

![Display settings](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/mod-menu-display.png)

</details>

<details>
<summary><strong>Global & local profiles</strong></summary>

- **Global saves** work across worlds and servers.
- **Local saves** belong to the current world or server.
- Select a profile and use **Convert to Local Profile** or **Convert to Global Profile** to move it.

![Profile settings](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/mod-menu-profiles.png)

</details>

<details>
<summary><strong>Auto-drop</strong></summary>

- Enable **Profile Auto-Drop** for a specific profile, or **Global Auto-Drop** in settings.
- Drops unwanted and excess items using your selected sorting method and delay. Locked slots are protected.

**Off by default.** Enable only if you want surplus items dropped on the ground.

![Auto-drop settings](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/mod-menu-profiles.png)

</details>

<details>
<summary><strong>Save on death</strong></summary>

- Keeps a temporary inventory snapshot every 10 seconds and records your death coordinates, even with an empty inventory.
- Return to the death location and pick up your items. Choose your Sort Priority in Recovery settings: Death Inventory uses the sorting key for recovery; Selected Inventory shows a separate **Sort Death** button beside your death coordinates.
- Recovery is temporary, never drops items, and does not change your saved profiles.

![Death coordinates and Sort Death button](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/death-inventory.png)

![Death recovery settings](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/mod-menu-recovery.png)

</details>

<details>
<summary><strong>Anti-cheat settings</strong></summary>

Open **Settings → Anti-Cheat**.

- **PvP Sorting Pause:** Pauses sorting for 7 seconds after attacking another player with a weapon.
- **Combat Timer:** Displays the remaining pause above the XP bar.
- **Block Auto-Totem:** Prevents automatic offhand totem placement without affecting manual sorting.

![Anti-cheat settings](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/mod-menu-anti-cheat.png)

![Combat timer](https://raw.githubusercontent.com/proxsyi/Remembertories/main/docs/screenshots/combat-countdown.png)

</details>

Supports modded items; results may vary. Always follow your server's rules.

## License

[MIT](https://github.com/proxsyi/Remembertories/blob/main/LICENSE) · Created by [@proxsyi](https://github.com/proxsyi).
