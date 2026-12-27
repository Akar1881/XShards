# XShards v2.0.0

A modern, lightweight, and bug-free shard economy plugin for **Spigot, Paper, and Purpur (1.17 – 1.21+)** featuring a customizable GUI shop, AFK rewards, daily login streaks, player-to-player transfers, cached leaderboards, PlaceholderAPI support, and optional Vault integration.

---

## Key Features

- **Shard Economy**: Thread-safe in-memory balance cache with async **SQLite (WAL)** or **MySQL (HikariCP)** persistence and automatic schema migrations.
- **Secure Customizable Shop (`/store`)**:
  - Backed by custom `InventoryHolder` GUIs (zero item-stealing or drag exploits).
  - Supports custom items, enchantments, NBT/components across 1.17–1.21+.
  - Customizable GUI title, size (9–54), per-item display names, and multi-line lore with legacy (`&`) and hex (`&#RRGGBB`) colors.
  - Built-in purchase confirmation menu.
- **Shard Transfers (`/transfer`, `/shardspay`, `/shards pay`)**:
  - Interactive confirmation GUI, min/max limits, and balance validation.
- **Multiple Earning Methods**:
  - **Playtime Rewards**: Configurable interval and amount.
  - **PvP Kill Rewards**: Per-victim cooldown to prevent kill farming.
  - **AFK Mode (`/afk`)**: Persistent AFK location, movement-checked countdown BossBar, ActionBar timer, damage/interaction protection, and automatic return on exit or restart.
  - **Daily Login Rewards**: Configurable streak multipliers (`easy`, `mid`, `hard`) with multiplier cap.
- **Cached Leaderboard (`/leaderboard`)**:
  - Async-refreshed top 100 cache so holograms and GUIs never lag the server.
  - Cleanly toggleable via `leaderboard.enabled`.
- **Integrations & Developer API**:
  - **PlaceholderAPI**: Player and server-wide (hologram) placeholders.
  - **Vault (Optional)**: Can register as a Vault Economy provider for plugins like UltraCosmetics.
  - **Java API**: Simple `XShardsAPI` for third-party plugins.

---

## Requirements

- **Minecraft Server**: Spigot, Paper, or Purpur **1.17 – 1.21+**
- **Java**: Java **17** or newer
- **Optional**: [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/), [Vault](https://www.spigotmc.org/resources/vault.34315/)

---

## Installation & Setup

1. Download `XShards-2.0.0.jar` (or build from source with `mvn clean package`).
2. Drop the JAR into your server's `plugins/` folder.
3. Start or restart your server.
4. Edit `plugins/XShards/config.yml` and `plugins/XShards/messages.yml` to customize settings.
5. Run `/xshards reload` to apply changes without restarting.

### Building from Source

```bash
git clone https://github.com/Akar1881/XShards.git
cd XShards
mvn clean package
```

The shaded plugin JAR will be generated at `target/XShards-2.0.0.jar`.

---

## Quick Command Reference

| Command | Aliases | Description | Permission |
| :--- | :--- | :--- | :--- |
| `/shards` | `/shard` | Check your shard balance | `xshards.use` |
| `/shards pay <player> <amount>` | `/transfer`, `/shardspay` | Send shards to another player | `xshards.transfer` |
| `/store` | `/shardshop`, `/sshop` | Open the shard shop | `xshards.shop` |
| `/leaderboard [page]` | `/shardstop`, `/lb` | View the top shard holders | `xshards.leaderboard` |
| `/afk` / `/quitafk` | — | Enter or exit AFK mode | `xshards.use` |
| `/shards <give\|remove\|set> <player> <amount>` | — | Modify a player's shards (Console & In-game) | `xshards.admin` |
| `/store add <slot> <price>` | — | Add held item to the shop | `xshards.admin` |
| `/store edit <slot> <price>` | — | Change item price | `xshards.admin` |
| `/store editname <slot> <name>` | — | Set custom item display name | `xshards.admin` |
| `/store editlore <slot> <l1\|l2>` | — | Set custom item lore (`\|` = newline) | `xshards.admin` |
| `/store remove <slot>` | — | Remove item from the shop | `xshards.admin` |
| `/setafk` / `/afkremove` | — | Set or remove the AFK area | `xshards.admin` |
| `/xshards <reload\|help\|info>` | — | Reload config or view plugin info | `xshards.admin` |

---

## PlaceholderAPI Placeholders

| Placeholder | Description |
| :--- | :--- |
| `%xshards_shards%` | Player's current shard balance |
| `%xshards_playershards%` | Alias for `%xshards_shards%` (backwards-compatible) |
| `%xshards_shards_formatted%` | Comma-formatted shard balance (e.g. `1,250`) |
| `%xshards_rank%` | Player's current leaderboard rank |
| `%xshards_streak%` | Player's current daily login streak |
| `%xshards_top_name_<rank>%` | Name of the player at `<rank>` (works in holograms!) |
| `%xshards_top_shards_<rank>%` | Shard count of the player at `<rank>` |

---

## Documentation

- [Commands & Permissions](docs/COMMANDS.md)
- [Configuration Guide](docs/CONFIGURATION.md)
- [Developer API & Integrations](docs/API.md)
- [Changelog](CHANGELOG.md)

---

## License

Licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE) for details.
