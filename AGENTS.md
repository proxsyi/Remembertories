# Remembertories project rules

- Buttons must describe what they control; tooltips should explain every setting option as a short, clear sentence on its own plain line, without bullet symbols; position and wrap tooltips within the visible screen.
- Bold option-name prefixes in ordinary tooltips, never body text, blue info, or red warnings.
- Use Minecraft-native terms (Multiplayer, Singleplayer, Survival, Inventory, Hotbar, Offhand), prioritizing clarity for new players over shortening.
- Apply the shared `CHEAT_WARNING` tooltip tag for safety-sensitive settings; maintain its exact red ! warning in one place. Use warnings only for settings with a real cheating concern. Use blue ? info only for helpful clarification not already stated by an option. Group info above warnings in one footer, separated from white option descriptions by one blank line, with normal equal spacing between footer lines.
- Settings tabs and Done stay fixed across tabs; change only the body. Label options clearly enough to understand at a glance; keep one control for each behavior and place profile-specific controls on the profile.
- Use Hotwire for Minecraft development updates, installs, and removals wherever supported.
- Every release must pass the isolated in-game drop/sort regression (`scripts/verify-drop-regression.sh 26.2` and `26.3`) and planner checks. Cover direct THROW without surplus on the cursor, alternating drop/sort, exact counts, full-stack merging, and drop-only completion; never weaken or skip this release gate.
