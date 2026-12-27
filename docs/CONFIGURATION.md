# Configuration Guide

## Storage (`config.yml`)

### SQLite (Default)
```yaml
storage:
  type: sqlite
  sqlite:
    file: storage/xshards.db
```
The path is resolved inside `plugins/XShards/`. SQLite runs in WAL mode with a single-writer HikariCP pool to prevent database lock errors.

### MySQL
```yaml
storage:
  type: mysql
  mysql:
    host: localhost
    port: 3306
    database: xshards
    user: root
    password: secret
    use-ssl: false
    pool-size: 10
```

## Silencing Messages (`messages.yml`)

- To silence a specific message, set its value to `""` (empty string).
- To silence earning notifications individually, set `message-enabled: false` under `earning.playtime`, `earning.kills`, or `earning.afk` in `config.yml`.
- To silence all non-error messages globally, set `settings.messages-enabled: false` in `messages.yml`.

## Vault Economy Integration

If you want plugins such as **UltraCosmetics** to use Shards via Vault:
```yaml
vault:
  register-as-economy: true
```
> **Note:** Only enable this if you want XShards to act as a Vault Economy provider. If you already use EssentialsX or CMI for your main money economy, leave this `false` and use `XShardsAPI` instead.
