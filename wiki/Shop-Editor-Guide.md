# 🏪 Shop Editor, Stock & Scheduling Guide

Everything in the XShards Shop is stored in **SQLite / MySQL** and can be built **100% visually in-game** using **`/store editor`** — no YAML editing required!

```mermaid
flowchart TD
    A["/store editor"] -->|"Click + Create Category"| B["Sign Input: Category ID"]
    A -->|"Click Arrange Category Slots"| C["Drag & Drop Categories"]
    A -->|"Right-Click Category"| D["Category Settings"]
    A -->|"Left-Click Category"| E["Category Items Editor"]
    E -->|"Click ANY item in your inventory"| F["Sign Input: Price -> Added!"]
    E -->|"Click Arrange Item Slots"| G["Drag & Drop Items"]
    E -->|"Click Existing Item"| H["Item Editor"]
    H -->|"Click Lore Editor"| I["Lore Editor + Drag & Drop Order"]
```

---

## 1. Main Shop Editor (`/store editor`)

![Shop Editor GUI Layout](diagrams/shop-editor-gui.svg)

- **Create a Category**: Hold any item (used as the icon) and click **`+`** (Slot 45) → type a 1-word ID (e.g. `christmas`) on the Sign GUI → done!
- **Resize Main Shop**: Click **`-9`** or **`+9`** to adjust between `9` and `54` slots.
- **Restock All**: Click **`⏱`** (Slot 53) to reset stock on every limited item (protected by a 5s safety confirmation).

---

## 2. Editing a Category (Right-Click Category)

![Category Settings GUI Layout](diagrams/category-settings-gui.svg)

1. **Right-Click** any category in `/store editor`.
2. **Display Name**: Click the Name Tag → type the colored title on the Sign (`&` and `&#RRGGBB` supported).
3. **Category Icon**: Click **any item in your own inventory below** to instantly set it as the category's icon!
4. **Limited-Time Event Schedule**:
   - Click **Start Date** → enter `2026-12-01` (or `2026-12-01 00:00`, or `clear`).
   - Click **End Date** → enter `2026-12-31`.
   - Outside this window, players will not see the category (admins still see it in `/store editor`).
5. **Delete Category**: Click the red **`✕`** (Slot 26) → 5-second safety confirmation.

---

## 3. Adding & Managing Items (Left-Click Category)

![Category Items Editor GUI Layout](diagrams/category-items-editor-gui.svg)

- **Add an Item (Zero Commands!)**: Simply **click ANY item in your own player inventory below** → enter the shard price on the Sign → the exact item (including custom enchants, NBT, potions, or shulkers) is added!
- **Edit an Item**: Click any existing item in the top GUI to open the **Item Editor**.
- **Reorder Items**: Click the **Compass (`🧭`)** to open the **Drag & Drop Slot Arranger**.

---

## 4. Editing an Item (Price, Stock, Auto-Restock & Delete)

![Item Editor GUI Layout](diagrams/item-editor-gui.svg)

- **Edit Price (`$`)**: Change the shard cost via Sign Input.
- **Max Stock (`📦`)**: Set `-1` for unlimited, or e.g. `1000` for limited stock. Once depleted, players see **OUT OF STOCK** and cannot buy.
- **Reset Stock Now (`↻`)**: Immediately refills stock to max (5s confirmation).
- **Auto-Restock (`ON/OFF` & `⏱`)**: Disabled by default! Toggle **ENABLED** and set the interval in minutes (e.g. `1440` = 24 hours).
- **Delete Item (`✕`)**: Protected by a 5-second safety confirmation.

---

## 5. Visual Lore Editor & Drag-and-Drop Reordering

![Lore Editor GUI Layout](diagrams/lore-editor-gui.svg)

- Click **`+`** to add a new text line (max 18 lines, supports `&`, `&#RRGGBB`, and `{price}`).
- Click the **Feather (`🪶`)** to add a **Blank Space (`\n`)** line between lore lines.
- **Left-Click** any line to edit it on a Sign; **Right-Click** to delete it.
- Click the **Compass (`🧭`)** to drag & drop lore lines into any order (earliest slot = Line #1!).

---

## 6. Drag-and-Drop Slot Arranger (Categories, Items & Lore)

![Slot Arranger GUI Layout](diagrams/slot-arrange-gui.svg)

- Drag items freely to any slot in the top inventory — zero slot overwrites!
- **Close GUI normally (`E` / `ESC`)** → saves the new layout and returns to the editor.
- **Hold `SHIFT` + Close** → cancels all changes and returns to the editor.

---

## 7. Safety Confirmations (5-Second Delay)

![Safety Confirmation GUI Layout](diagrams/confirm-gui.svg)

Destructive actions (**Delete Category**, **Delete Item**, **Clear All Lore**, **Restock All/Category/Item**, **`/afkremove`**, **`/xshards place undo`**) display a 5-second countdown before the Confirm button unlocks. Admins with `xshards.bypass.confirm` bypass the delay, and delays can be customized in `config.yml`.

---

## 8. Player Shopping: Single Buy, Bulk Buy & Shift-Inspect

![Bulk Buy Menu Layout](diagrams/bulk-buy-gui.svg)

- **Left-Click** an item → **Buy 1** (with confirmation).
- **Right-Click** an item → **Bulk Buy Menu** (`-64`, `-10`, `-1`, `+1`, `+10`, `+64`). Automatically caps at remaining stock (e.g. if only `60` remain and you click `+64`, it caps at `60` and notifies you).
- **Hold `SHIFT`** → inspect the item's exact original custom name, lore, and enchantments (hidden by default in the shop).

---

[![Apex Hosting Partner](../assets/837x80%20General.png)](https://apexhost.gg/akar1881)

