# 🔐 Permissions (LuckPerms) & Configuration

## Permissions Reference

| Permission | Default | Description |
| :--- | :---: | :--- |
| `xshards.use` | `true` | Basic `/shards`, `/afk`, `/quitafk`, `/imstuck` commands |
| `xshards.shop` | `true` | Open `/store` and purchase items |
| `xshards.transfer` | `true` | Transfer shards via `/transfer`, `/shardspay`, `/shards pay` |
| `xshards.leaderboard` | `true` | View `/leaderboard` |
| `xshards.bypass.confirm` | `false` | Bypass safety confirmation menus & 5-second delays |
| `xshards.bypass.afkcountdown` | `false` | Teleport into AFK mode instantly (skip 5s countdown) |
| `xshards.afk.nomusic` | `false` | Mute the AFK Citadel ambient music for this player/group |
| `xshards.admin` | `op` | Full admin access (`/store editor`, `/leaderboard editor`, `/shards give/remove/set`, `/xshards place`, `/xshards reload`) |

### LuckPerms Examples
Give VIPs instant AFK teleport (no 5s wait):
```text
/lp group vip permission set xshards.bypass.afkcountdown true
```
Let a player mute AFK Citadel music:
```text
/lp user PlayerName permission set xshards.afk.nomusic true
```

## Key `config.yml` Settings
- **`storage.type`**: `sqlite` (default) or `mysql` (HikariCP pooled).
- **`afk-palace.music-enabled`** / **`afk-palace.particles-enabled`**: Toggle Citadel music or particles globally.
- **`confirmations.delete-delay-seconds`** / **`restock-delay-seconds`**: Adjust or disable the 5-second safety confirmation delays.
- **`vault.register-as-economy`**: Optional Vault Economy provider (`false` by default).

---

[![Apex Hosting Partner](../assets/837x80%20General.png)](https://apexhost.gg/akar1881)

