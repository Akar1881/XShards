# Changelog

## [2.0.0] - Full Remaster

### Architecture & Modernization
- Complete clean-room rewrite with modular package structure (`api`, `command`, `config`, `gui`, `hook`, `listener`, `manager`, `model`, `storage`, `util`).
- Full support for **Spigot / Paper / Purpur 1.17 – 1.21+** targeting Java 17.
- Added **HikariCP** connection pooling for MySQL and single-writer WAL pooling for SQLite.
- Added automatic **SchemaMigrator** to upgrade existing v1.x databases seamlessly.
- Added `BukkitObjectOutputStream` item serialization with automatic fallback for v1.x databases.
- Added hex color (`&#RRGGBB`) support alongside legacy `&` color codes.
- Added full tab completion for all commands.

### Bug Fixes (GitHub Issues)
- **Fixed #22**: `/leaderboard` now respects `leaderboard.enabled: false`.
- **Fixed #20**: Automatic database migration adds missing `display_name` and `lore` columns to `shop_items`.
- **Fixed #19**: Rebuilt transfer confirmation GUI using `InventoryHolder` — confirm/cancel clicks now work reliably.
- **Fixed #18**: Added `/shardspay`, `/shardpay`, and `/shards pay <player> <amount>` aliases.
- **Fixed #17**: `/shards remove`, `/shards give`, and `/shards set` now work from both console and in-game.
- **Fixed #16**: Eliminated `stmt pointer is closed` and SQLite lock errors via HikariCP + async leaderboard caching.
- **Fixed #15**: Normalized SQLite path inside `plugins/XShards/` to prevent duplicate plugin folders.
- **Fixed #14/#13**: Replaced title-based GUI checks with `InventoryHolder` + `InventoryDragEvent` cancellation so items can never be stolen from the shop.
- **Fixed #21**: Added optional Vault Economy integration (`vault.register-as-economy`) and public `XShardsAPI`.
- **Fixed AFK & PlaceholderAPI issues**: AFK never touches player inventories, persists AFK location across restarts, cleanly restores players on join, and PlaceholderAPI top placeholders work in server-wide holograms.
