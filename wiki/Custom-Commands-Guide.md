# ⚡ Custom Commands (`commands.yml`) Guide

`plugins/XShards/commands.yml` gives you full control over both **built-in commands** and **custom dedicated commands** — hot-reloaded with `/xshards reload`!

```mermaid
flowchart LR
    U["Player types /christmassales"] --> CM["CustomCommandManager"]
    CM -->|"Dispatches"| T["/store christmas"]
    T --> GUI["Opens Christmas Category GUI directly!"]
```

## 1. Enable / Disable Built-in Commands
Want to disable `/store` or `/shards` and only expose your own custom command names? Set `enabled: false`:
```yaml
built-in-commands:
  shards:
    enabled: true
  store:
    enabled: true
  xshards:
    enabled: true
```

## 2. Create Custom Top-Level Commands
Turn any XShards command + arguments into a single-word command:
```yaml
custom-commands:
  christmassales:
    enabled: true
    target: "store christmas"
    description: "Open the Christmas Shard Sale"
    aliases: ["xmassale"]
    permission: "xshards.shop"

  shardbal:
    enabled: true
    target: "shards balance"
    description: "Check shard balance"
    aliases: []
    permission: "xshards.use"
```
- Extra arguments typed by the player are automatically appended (e.g., `/shardbal Steve` → `shards balance Steve`).
- Custom command keys must be a **single word** (no spaces) and cannot be `xshards`.

---

[![Apex Hosting Partner](../assets/837x80%20General.png)](https://apexhost.gg/akar1881)

