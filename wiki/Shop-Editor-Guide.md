# 🏪 Shop Editor, Stock & Scheduling Guide

Everything in the XShards Shop is stored in **SQLite / MySQL** and can be built 100% visually in-game using **`/store editor`**.

![Shop Editor GUI Layout](diagrams/shop-editor-gui.svg)

![Bulk Buy Menu Layout](diagrams/bulk-buy-gui.svg)

```mermaid
flowchart TD
    A["/store editor"] -->|"Click + Create Category"| B["Sign Input: Category ID"]
    A -->|"Click Arrange Category Slots"| C["Drag & Drop Categories"]
    A -->|"Right-Click Category"| D["Category Settings: Size, Icon, Dates, Delete"]
    A -->|"Left-Click Category"| E["Category Items Editor"]
    E -->|"Click ANY item in your inventory"| F["Sign Input: Price -> Added!"]
    E -->|"Click Arrange Item Slots"| G["Drag & Drop Items"]
    E -->|"Click Existing Item"| H["Item Editor: Price, Stock, Auto-Restock, Lore Editor"]
```

## Step-by-Step: Creating a Limited-Time Christmas Category

1. Run **`/store editor`**.
2. Hold a festive icon (e.g., `SPRUCE_SAPLING`) and click **+ Create Category**.
3. Type `christmas` on line 1 of the Sign GUI and click Done.
4. **Right-Click** the new category to open **Category Settings**:
   - Set **Display Name** (e.g., `&c&lChristmas Sale`).
   - Set **Start Date** (`2026-12-01`) and **End Date** (`2026-12-31`). Outside those dates, players won't see the category (admins still see it in `/store editor`).
   - Click **Category Icon** or click any item in your own inventory to change the icon.
5. **Left-Click** the category to open **Edit Items**:
   - **Click any item in your own inventory** (including custom/enchanted items!) → enter the shard price on the Sign → done!
   - Click the added item to open **Item Editor**:
     - **Set Max Stock**: Enter `1000` (or `-1` for unlimited). Once 1,000 are sold, it shows **OUT OF STOCK**.
     - **Auto-Restock**: Click to toggle **ENABLED / DISABLED** and set the interval in minutes (e.g., `1440` = 24h).
     - **Open Lore Editor GUI**: Add text lines, click the **Feather** (`+ Add Blank Space (\n)`) for spacing, and click **Drag & Drop Reorder** to arrange lines visually!
6. Click **Arrange Item Slots** (or **Arrange Category Slots**) to drag & drop everything into your ideal layout:
   - **Close GUI normally** → saves positions.
   - **Hold SHIFT + Close** → cancels without saving.

## Player Shopping Controls
- **Left-Click** an item → **Buy 1** (with confirmation).
- **Right-Click** an item → **Bulk Buy Menu** (`-64`, `-10`, `-1`, `+1`, `+10`, `+64`, capped at remaining stock).
- **Hold SHIFT** → inspect the item's exact original custom name, lore, and enchantments.
