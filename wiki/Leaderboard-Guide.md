# 🏆 Leaderboard & Filter Editor Guide

## 1. Player Leaderboard View (`/leaderboard`)

![Leaderboard GUI Layout](diagrams/leaderboard-gui.svg)

```mermaid
flowchart LR
    LB["/leaderboard"] --> F1["Highest Shards"]
    F1 -->|"Click Hopper"| F2["Online Players Only"]
    F2 -->|"Click Hopper"| F3["Highest Daily Streak"]
    F3 -->|"Click Hopper"| F4["Lowest Shards"]
```

Players can browse all ranked shard holders, see their own stats on the **Your Stats** head, and click the **Hopper (`⚙`)** to cycle live filters:
1. **Highest Shards** (default)
2. **Online Players Only**
3. **Highest Daily Streak**
4. **Lowest Shards**

---

## 2. In-Game Leaderboard Editor (`/leaderboard editor`)

![Leaderboard Editor GUI Layout](diagrams/leaderboard-editor-gui.svg)

Admins with `xshards.admin` can customize the leaderboard live:
- **Cycle GUI Size (Slot 10)**: Switch between `27`, `36`, `45`, or `54` slots.
- **Edit GUI Title (Slot 12)**: Opens Sign Input (supports `&` and `&#RRGGBB` hex colors).
- **Cycle Default Filter (Slot 14)**: Choose which filter opens by default.
- **Bottom Bar Filler (Slot 16)**:
  - **Click ANY item in your own inventory below** to set it as the custom filler item!
  - **Right-Click** Slot 16 to toggle between `NONE` and `GRAY_STAINED_GLASS_PANE`.
- **Preview Leaderboard (Slot 22)**: Instantly test your updated leaderboard.

---

## 3. Hologram Leaderboards (PlaceholderAPI)
Use with **DecentHolograms** or **HolographicDisplays** (cached asynchronously — zero main-thread lag!):
```text
&6#1 &e%xshards_top_name_1% &7- &d%xshards_top_shards_1% Shards
&6#2 &e%xshards_top_name_2% &7- &d%xshards_top_shards_2% Shards
&6#3 &e%xshards_top_name_3% &7- &d%xshards_top_shards_3% Shards
```

---

[![Apex Hosting Partner](../assets/837x80%20General.png)](https://apexhost.gg/akar1881)

