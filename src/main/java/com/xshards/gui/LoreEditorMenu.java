package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Visual Lore Editor GUI (max 18 lore lines):
 * - Add new text lore lines
 * - Add blank/empty spacer lines (\n between lines)
 * - Open Drag-and-Drop Reorder GUI (whichever item is first becomes Line #1!)
 * - Left-Click to edit a line, Right-Click to delete a line
 */
public class LoreEditorMenu extends MenuHolder {
    public static final int MAX_LORE_LINES = 18;
    private static final int ADD_LINE_SLOT = 18;
    private static final int ADD_BLANK_SLOT = 20;
    private static final int DRAG_ORDER_SLOT = 22;
    private static final int CLEAR_SLOT = 24;
    private static final int BACK_SLOT = 26;

    private final XShards plugin;
    private final ShopCategory category;
    private final int itemSlot;
    private final ShopItem item;

    public LoreEditorMenu(XShards plugin, ShopCategory category, int itemSlot, ShopItem item) {
        super(27, ColorUtil.colorize("&d&lLore Editor (Max " + MAX_LORE_LINES + ")"));
        this.plugin = plugin;
        this.category = category;
        this.itemSlot = itemSlot;
        this.item = item;
    }

    @Override
    public void populate() {
        inventory.clear();
        List<String> lines = new ArrayList<>(item.getCustomLore());
        for (int i = 0; i < Math.min(lines.size(), MAX_LORE_LINES); i++) {
            String line = lines.get(i);
            boolean blank = line.isEmpty();
            ItemStack paper = new ItemStack(blank ? Material.LIGHT_GRAY_STAINED_GLASS_PANE : Material.PAPER);
            ItemMeta meta = paper.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtil.colorize(blank ? "&8Line #" + (i + 1) + " (Blank / \\n)" : "&eLine #" + (i + 1)));
                meta.setLore(ColorUtil.colorize(Arrays.asList(
                        blank ? "&8<empty line>" : "&f" + line,
                        "",
                        "&aLeft-Click: &7Edit text",
                        "&cRight-Click: &7Delete line"
                )));
                paper.setItemMeta(meta);
            }
            inventory.setItem(i, paper);
        }

        inventory.setItem(ADD_LINE_SLOT, button(Material.EMERALD, "&a&l+ Add Lore Line",
                "&7Lines: &f" + lines.size() + "&7/" + MAX_LORE_LINES,
                "&7Supports &a& &7and &#FF55FFcolors &7+ {price}"));
        inventory.setItem(ADD_BLANK_SLOT, button(Material.FEATHER, "&f&l+ Add Blank Space (\\n)",
                "&7Adds an empty spacer line between lore lines"));
        inventory.setItem(DRAG_ORDER_SLOT, button(Material.COMPASS, "&e&lDrag & Drop Reorder",
                "&7Drag lines into any order!",
                "&7First item = Line #1 | Close = Save"));
        inventory.setItem(CLEAR_SLOT, button(Material.BARRIER, "&c&lClear All Lore",
                "&7Resets item to default shop lore"));
        inventory.setItem(BACK_SLOT, button(Material.ARROW, "&e« Back to Item Editor"));
    }

    private ItemStack button(Material mat, String name, String... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
            meta.setLore(ColorUtil.colorize(Arrays.asList(lore)));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        List<String> lines = new ArrayList<>(item.getCustomLore());
        Runnable reopen = () -> new LoreEditorMenu(plugin, category, itemSlot, item).open(player);

        if (slot == ADD_LINE_SLOT) {
            if (lines.size() >= MAX_LORE_LINES) {
                player.sendMessage(ColorUtil.colorize("&cMaximum of " + MAX_LORE_LINES + " lore lines reached!"));
                return;
            }
            plugin.getChatPromptManager().prompt(player, "Enter new lore line:", input -> {
                lines.add(input);
                item.setCustomLore(lines);
                plugin.getShopManager().saveAllAsync();
                reopen.run();
            }, reopen);
            return;
        }

        if (slot == ADD_BLANK_SLOT) {
            if (lines.size() >= MAX_LORE_LINES) {
                player.sendMessage(ColorUtil.colorize("&cMaximum of " + MAX_LORE_LINES + " lore lines reached!"));
                return;
            }
            lines.add("");
            item.setCustomLore(lines);
            plugin.getShopManager().saveAllAsync();
            populate();
            return;
        }

        if (slot == DRAG_ORDER_SLOT) {
            new LoreArrangeMenu(plugin, category, itemSlot, item).open(player);
            return;
        }

        if (slot == CLEAR_SLOT) {
            ActionConfirmMenu.request(plugin, player, "delete", "&cConfirm Clear All Lore",
                    "Clear all custom lore lines on this item", () -> {
                        item.setCustomLore(null);
                        plugin.getShopManager().saveAllAsync();
                        reopen.run();
                    }, reopen);
            return;
        }

        if (slot == BACK_SLOT) {
            new ItemEditorMenu(plugin, category, itemSlot, item).open(player);
            return;
        }

        if (slot >= 0 && slot < lines.size()) {
            if (event.getClick() == ClickType.RIGHT) {
                lines.remove(slot);
                item.setCustomLore(lines.isEmpty() ? null : lines);
                plugin.getShopManager().saveAllAsync();
                populate();
            } else if (event.getClick() == ClickType.LEFT) {
                int idx = slot;
                plugin.getChatPromptManager().prompt(player, "Enter new text for Line #" + (idx + 1) + ":", input -> {
                    lines.set(idx, input);
                    item.setCustomLore(lines);
                    plugin.getShopManager().saveAllAsync();
                    reopen.run();
                }, reopen);
            }
        }
    }

    /**
     * Pure Drag-and-Drop Lore Reorder GUI:
     * Whichever item is placed earliest (slot 0 -> 17) becomes Line #1, #2, etc.
     * Close normally to Save; hold SHIFT + Close to Cancel.
     */
    private static class LoreArrangeMenu extends MenuHolder {
        private final XShards plugin;
        private final ShopCategory category;
        private final int itemSlot;
        private final ShopItem item;
        private final NamespacedKey lineKey;
        private org.bukkit.boss.BossBar hintBar;

        LoreArrangeMenu(XShards plugin, ShopCategory category, int itemSlot, ShopItem item) {
            super(18, ColorUtil.colorize("&e&lDrag Lore Order"));
            this.plugin = plugin;
            this.category = category;
            this.itemSlot = itemSlot;
            this.item = item;
            this.lineKey = new NamespacedKey(plugin, "lore_line_text");
        }

        @Override
        public void open(Player player) {
            super.open(player);
            hintBar = Bukkit.createBossBar(
                    ColorUtil.colorize("&a&lClose = Save Order &8| &c&lShift + Close = Cancel"),
                    org.bukkit.boss.BarColor.YELLOW,
                    org.bukkit.boss.BarStyle.SOLID);
            hintBar.addPlayer(player);
        }

        @Override
        public boolean allowDragAndDrop() {
            return true;
        }

        @Override
        public void populate() {
            inventory.clear();
            List<String> lines = item.getCustomLore();
            for (int i = 0; i < Math.min(lines.size(), MAX_LORE_LINES); i++) {
                String text = lines.get(i);
                boolean blank = text.isEmpty();
                ItemStack stack = new ItemStack(blank ? Material.LIGHT_GRAY_STAINED_GLASS_PANE : Material.PAPER);
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(ColorUtil.colorize(blank ? "&8(Blank / \\n)" : "&f" + text));
                    meta.getPersistentDataContainer().set(lineKey, PersistentDataType.STRING, text);
                    stack.setItemMeta(meta);
                }
                inventory.setItem(i, stack);
            }
        }

        @Override
        public void handleClick(InventoryClickEvent event) {
        }

        @Override
        public void handleClose(InventoryCloseEvent event) {
            if (!(event.getPlayer() instanceof Player)) {
                return;
            }
            Player player = (Player) event.getPlayer();
            if (player.getItemOnCursor() != null && player.getItemOnCursor().getType() != Material.AIR) {
                player.setItemOnCursor(null);
            }

            if (hintBar != null) {
                hintBar.removeAll();
                hintBar = null;
            }
            if (player.isSneaking()) {
                player.sendMessage(ColorUtil.colorize("&cCancelled lore reorder (Shift + Close)."));
            } else {
                List<String> ordered = new ArrayList<>();
                for (int i = 0; i < inventory.getSize(); i++) {
                    ItemStack s = inventory.getItem(i);
                    if (s != null && s.hasItemMeta()) {
                        String text = s.getItemMeta().getPersistentDataContainer().get(lineKey, PersistentDataType.STRING);
                        if (text != null) {
                            ordered.add(text);
                        }
                    }
                }
                item.setCustomLore(ordered.isEmpty() ? null : ordered);
                plugin.getShopManager().saveAllAsync();
                player.sendMessage(ColorUtil.colorize("&aSaved new lore order!"));
            }

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    new LoreEditorMenu(plugin, category, itemSlot, item).open(player);
                }
            });
        }
    }
}
