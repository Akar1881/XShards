# 🏆 Leaderboard & Filter Editor Guide

![Leaderboard Showcase](../assets/Screenshot%202026-12-27%20195125.png)

```mermaid
flowchart LR
    LB["/leaderboard"] --> F1["Highest Shards"]
    F1 -->|"Click Hopper"| F2["Online Players Only"]
    F2 -->|"Click Hopper"| F3["Highest Daily Streak"]
    F3 -->|"Click Hopper"| F4["Lowest Shards"]
```

## Player View (`/leaderboard`)
Players can browse all ranked shard holders and click the **Hopper** button in the bottom bar to cycle live filters:
1. **Highest Shards** (default)
2. **Online Players Only**
3. **Highest Daily Streak**
4. **Lowest Shards**

## In-Game Editor (`/leaderboard editor`)
Admins with `xshards.admin` can customize the leaderboard live:
- **Cycle GUI Size**: `27`, `36`, `45`, or `54` slots.
- **Edit GUI Title**: Opens Sign GUI (supports `&` and `&#RRGGBB` hex colors).
- **Cycle Default Filter**: Choose which filter opens first.
- **Bottom Bar Filler**:
  - **Click ANY item in your own inventory** (or Left-Click while holding an item) to set it as the custom filler item!
  - **Right-Click** to toggle between `NONE` and `GRAY_STAINED_GLASS_PANE`.

## Hologram Leaderboards (PlaceholderAPI)
Use with **DecentHolograms** or **HolographicDisplays** (cached asynchronously — zero main-thread lag!):
```text
&6#1 &e%xshards_top_name_1% &7- &d%xshards_top_shards_1% Shards
&6#2 &e%xshards_top_name_2% &7- &d%xshards_top_shards_2% Shards
&6#3 &e%xshards_top_name_3% &7- &d%xshards_top_shards_3% Shards
```
