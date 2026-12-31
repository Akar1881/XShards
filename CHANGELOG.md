# Changelog

## [2.0.1] - Update Checker, In-Game Changelog & Partner Update

### Added
- **Async Modrinth Update Checker**: Automatically checks Modrinth on startup for newer XShards releases with zero main-thread lag.
- **In-Game Changelog (`/xshards changelog`)**: OPs/admins receive a clickable **`[Wanna see changelog?]`** button on join when an update is available, printing the latest Modrinth release notes directly in chat alongside a **`[Download on Modrinth]`** button.
- **Apex Hosting Partner Notice**: Subtle clickable hosting tip for OPs/admins on join.
- **Complete Visual SVG Wiki**: Added custom Minecraft-style SVG GUI diagrams for all 10 plugin GUIs in `wiki/diagrams/`.
- **Dynamic Modrinth Release Versions**: Release workflow now auto-fetches every Minecraft release version from `1.17` to the latest.

## [2.0.0] - The Complete Remaster

### Major New Features
- **Categorized, Limited-Stock & Scheduled Shard Shop (`/store` & `/store editor`)**:
  - Custom main menu (9–54 slots) and unlimited categories (9–54 slots each) with custom icons and optional **start/end event date schedules** (e.g., Christmas-only categories).
  - **Left-Click = Buy 1** | **Right-Click = Bulk Buy Menu** (`-64`, `-10`, `-1`, `+1`, `+10`, `+64`) with strict stock cap enforcement.
  - **Exact Custom Item Support**: Delivers custom/enchanted/NBT items 100% untouched on purchase; hides original name & lore in the shop until players **Hold SHIFT** to inspect.
  - **100% In-Game Visual Editor**: Click any item in your own inventory to add it, **Drag-and-Drop** slot arranger (`Close = Save`, `Shift + Close = Cancel`), **Hypixel-style Sign Input**, **Drag-and-Drop Lore Editor** with blank-line (`\n`) spacers, optional **Auto-Restock**, and configurable **5-second safety confirmations**.
- **Colossal Dark Fantasy AFK Citadel (`/xshards place afkpalace`)**:
  - Lag-free batched generator for a **109×109×58** circular obsidian & amethyst fortress (fits 1,000+ players across 3 tiered floors) with **4 curved half-slab staircases**, **12 orbiting flying crystal guardians**, **animated color-shifting stained-glass dome**, **relaxing repeating ambient music beats**, and `/xshards place undo`.
  - **100% Peaceful & Escape-Proof AFK Mode**: Blocks PvP, damage, hunger, griefing, Ender Pearls, and Chorus Fruit, plus **`/imstuck`** to teleport back to the AFK landing spot.
- **Customizable & Filterable Leaderboard (`/leaderboard` & `/leaderboard editor`)**:
  - Live filter hopper cycling **Highest Shards**, **Online Players Only**, **Highest Daily Streak**, and **Lowest Shards**, plus a **Your Stats** head and custom filler item support.
- **Dynamic Custom Commands (`commands.yml`)**:
  - Map any XShards command + arguments to a dedicated single-word top-level command (e.g., `/christmassales` → `/store christmas`) and toggle any built-in command on/off.
- **Database, Permissions & Integrations**:
  - **SQLite (WAL) & MySQL (HikariCP)** with automatic schema migrations — all player data, shop categories, items, stocks, streaks, and AFK locations stored cleanly in the database.
  - **LuckPerms Permissions**: `xshards.bypass.confirm`, `xshards.bypass.afkcountdown`, `xshards.afk.nomusic`.
  - **PlaceholderAPI** (player + server-wide hologram placeholders), optional **Vault Economy**, and public **`XShardsAPI`**.

### Bug Fixes (GitHub Issues)
- Fixed `#22` (`/leaderboard` respecting `leaderboard.enabled: false`), `#21` (Vault/API integration), `#20` (automatic DB schema migration), `#19` (transfer confirmation GUI), `#18` (`/shardspay` alias), `#17` (console `/shards remove`), `#16` (HikariCP + async leaderboard cache eliminating SQLite locks), `#15` (duplicate plugin folders), `#14/#13` (exploit-proof `InventoryHolder` GUIs), and Paper 26.4+ particle compatibility.
