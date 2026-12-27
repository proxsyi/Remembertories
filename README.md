# Remembertories

Client-side Fabric inventory layouts for Minecraft 26.2 and 26.3.

- Open your inventory. **+ / −** at top-left shows or hides controls.
- **Save** remembers the current layout. Arrows cycle previews when several exist.
- **Prefer**: click an item, then its preferred slots in order; confirm. Gold marks preferred slots.
- **Lock**: click slots to protect them. Red marks locked slots.
- **⚙**: cycle Layouts, Rules, and Settings without leaving the inventory.
- Sorting uses normal inventory actions, respects manual changes, and falls back to delay only after repeated rejected moves.
- Auto-drop is off by default. Enable only if you want unsaved items thrown out; locked and manually placed items are exempt.

## Development

Java 25, Fabric Loom. Build with `./gradlew -Pminecraft_version=26.2 build` or `./gradlew -Pminecraft_version=26.3 build`.

Local configuration only. No server dependency. Test release builds in a disposable world.
