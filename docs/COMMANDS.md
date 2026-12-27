# Commands & Permissions

## Player Commands

| Command | Aliases | Description | Permission |
| :--- | :--- | :--- | :--- |
| `/shards` | `/shard` | View your own shard balance | `xshards.use` |
| `/shards balance` | `/shards bal` | View your own shard balance | `xshards.use` |
| `/shards pay <player> <amount>` | `/transfer`, `/shardspay`, `/shardpay` | Open confirmation GUI to send shards | `xshards.transfer` |
| `/store` | `/shardshop`, `/sshop` | Open the Shard Shop GUI | `xshards.shop` |
| `/leaderboard [page]` | `/shardstop`, `/topShards`, `/lb` | Open the paginated Leaderboard GUI | `xshards.leaderboard` |
| `/afk` | — | Start countdown to enter AFK mode | `xshards.use` |
| `/quitafk` | — | Exit AFK mode and return to previous location | `xshards.use` |
| `/xshards help` | — | Display command help | `xshards.use` |

## Admin Commands (`xshards.admin`)

All `/shards` admin commands work from **both console and in-game**.

| Command | Description |
| :--- | :--- |
| `/shards balance <player>` | Check another player's shard balance |
| `/shards give <player> <amount>` | Add shards to a player |
| `/shards remove <player> <amount>` | Remove shards from a player |
| `/shards set <player> <amount>` | Set a player's exact shard balance |
| `/store add <slot> <price>` | Add the item in your main hand to `<slot>` |
| `/store edit <slot> <price>` | Update the price of the item in `<slot>` |
| `/store editname <slot> <name>` | Set a custom display name (supports `&` and `&#RRGGBB`) |
| `/store editlore <slot> <line1\|line2>` | Set custom lore lines separated by `\|` (supports `{price}`) |
| `/store remove <slot>` | Remove the item in `<slot>` |
| `/setafk` | Set the server AFK teleport location to your current position |
| `/afkremove` | Remove the configured AFK location |
| `/xshards reload` | Reload `config.yml`, `messages.yml`, and reconnect storage if changed |
| `/xshards info` | Show plugin version and active storage backend |
