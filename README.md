<div align="center">

<img src="assets/icon.png" alt="XShards Icon" width="128" height="128"/>

# 💎 XShards v2.0.0

**The Modern, All-in-One Shard Economy, Categorized Shop, AFK Citadel & Leaderboard Plugin**  
*Built for Spigot, Paper & Purpur **1.17 – 1.21+ / 26.4+***

[![Modrinth Downloads](https://img.shields.io/modrinth/dt/xshards?style=for-the-badge&color=00AF5C)](https://modrinth.com/plugin/xshards/versions)
[![Java](https://img.shields.io/badge/Java-17%2B-orange?style=for-the-badge&logo=openjdk)](https://adoptium.net/)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.17--26.4%2B-brightgreen?style=for-the-badge)](https://papermc.io/)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge)](LICENSE)
[![Build](https://img.shields.io/github/actions/workflow/status/Akar1881/XShards/build.yml?branch=main&style=for-the-badge&label=Build)](https://github.com/Akar1881/XShards/actions)

![Grand Dark Fantasy AFK Citadel](assets/2026-12-27_21.02.13.png)

<br/>

[![Host your Minecraft server with Apex Hosting](assets/849x141%20General.png)](https://apexhost.gg/akar1881)

*Need a fast, lag-free Minecraft server for XShards? Support development by hosting with **[Apex Hosting](https://apexhost.gg/akar1881)**!*

</div>

---

## ✨ Why XShards v2.0?

- **💎 Fast SQLite & MySQL Storage** — Powered by **HikariCP** with automatic schema migrations. Zero YAML clutter: all player balances, shop categories, items, stocks, streaks, and AFK data live cleanly in your database.
- **🏪 Categorized, Limited-Stock & Scheduled Shop (`/store`)**
  - Custom main menu (9–54 slots) with unlimited categories, custom icons, and **event date schedules** (e.g., Christmas-only categories!).
  - **Left-Click = Buy 1** | **Right-Click = Bulk Buy Menu** (`-64`..`+64` with strict stock cap enforcement).
  - **Exact Custom Item Support**: Add any custom/modded/enchanted item — delivered 100% untouched on purchase. Original name & lore stay hidden in the shop until players **Hold SHIFT** to inspect!
  - **100% In-Game Visual Shop Editor (`/store editor`)**: Click any item in your inventory to add it, **Drag & Drop** slot arranger, **Hypixel-style Sign Input**, visual **Drag-and-Drop Lore Editor** with blank-line spacers, optional **Auto-Restock**, and **5-second safety confirmations**.
- **🏰 Built-in Colossal Dark Fantasy AFK Citadel (`/xshards place afkpalace`)**
  - Spawns a **109×109×58** circular obsidian & amethyst fortress with **3 tiered floors**, **4 curved half-slab staircases**, **12 orbiting flying crystal guardians**, **animated color-shifting stained-glass dome**, **relaxing repeating ambient music beats**, and **100% peaceful anti-grief / anti-escape AFK protection** (+ `/imstuck`).
- **🏆 Customizable & Filterable Leaderboard (`/leaderboard` & `/leaderboard editor`)**
  - Filter live between **Highest Shards**, **Online Players Only**, **Highest Daily Streak**, and **Lowest Shards** with custom filler items.
- **⚡ Dynamic Custom Commands (`commands.yml`)**
  - Turn any subcommand or shop category into a dedicated top-level command (e.g. `/christmassales` → `/store christmas`) and toggle any built-in command on/off.
- **🔌 PlaceholderAPI, Vault & Developer API** — Ready for holograms, scoreboards, and third-party plugins.

---

## 📸 Screenshots

| Dark Fantasy AFK Citadel | Shop & GUI Showcase |
| :---: | :---: |
| ![Citadel](assets/2026-12-27_21.02.13.png) | ![Showcase 1](assets/Screenshot%202026-12-27%20195117.png) |
| ![Showcase 2](assets/Screenshot%202026-12-27%20195125.png) | ![Showcase 3](assets/Screenshot%202026-12-27%20195137.png) |

---

## 🗺️ How Everything Connects

```mermaid
flowchart LR
    P["Player"] -->|"/shards, /afk, /daily"| E["Earn Shards"]
    E -->|"SQLite / MySQL"| DB[("HikariCP Database")]
    P -->|"/store or /christmassales"| S["Categorized Shop"]
    S -->|"Left-Click"| B1["Single Buy"]
    S -->|"Right-Click"| B2["Bulk Buy Menu"]
    P -->|"/leaderboard"| L["Filterable Leaderboard"]
    A["Admin"] -->|"/store editor"| SE["Visual Shop & Lore Editor"]
    A -->|"/leaderboard editor"| LE["Leaderboard Editor"]
    A -->|"/xshards place afkpalace"| C["Dark Fantasy AFK Citadel"]
```

---

## 📚 Full Documentation & Wiki

Check out the complete step-by-step guides in the [`wiki/`](wiki/Home.md) folder:
- 📖 [Wiki Home & Quick Start](wiki/Home.md)
- 🏪 [Shop Editor, Stock & Scheduling Guide](wiki/Shop-Editor-Guide.md)
- 🏆 [Leaderboard & Filter Editor Guide](wiki/Leaderboard-Guide.md)
- ⚡ [Custom Commands (`commands.yml`) Guide](wiki/Custom-Commands-Guide.md)
- 🏰 [AFK Mode & Dark Fantasy Citadel Guide](wiki/AFK-Citadel-Guide.md)
- 🔐 [Permissions (LuckPerms) & Configuration](wiki/Permissions-and-Config.md)
- 💻 [Developer API](docs/API.md)

---

## 📦 Installation

1. Download **`XShards-2.0.0.jar`** from [Modrinth](https://modrinth.com/plugin/xshards/versions).
2. Drop it into your server's `plugins/` folder (Java 17+ required).
3. Start your server and configure `config.yml`, `messages.yml`, and `commands.yml`.
4. Run `/xshards reload` to apply changes live!

---

<div align="center">

[![Apex Hosting Partner](assets/837x80%20General.png)](https://apexhost.gg/akar1881)

</div>
