package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Visual multi-line Lore Editor GUI:
 * - Add new lore lines
 * - Edit any line in chat
 * - Reorder lines (Shift-Left = Up, Shift-Right = Down)
 * - Right-Click to delete a line
 * - Backspace button to remove the last line
 */
public class LoreEditorMenu extends MenuHolder {
    private static final int ADD_SLOT = 45;
    private static final int BACKSPACE_SLOT = 47;
    private static final int CLEAR_SLOT = 49;
    private static final int BACK_SLOT = 53;

    private final XShards plugin;
    private final ShopCategory category;
    private final int itemSlot;
    private final ShopItem item;

    public LoreEditorMenu(XShards plugin, ShopCategory category, int itemSlot, ShopItem item) {
        super(54, ColorUtil.colorize("&d&lLore Editor (Slot " + itemSlot + ")"));
        this.plugin = plugin;
        this.category = category;
        this.itemSlot = itemSlot;
        this.item = item;
    }

    @Override
    public void populate() {
        inventory.clear();
        List<String> lines = new ArrayList<>(item.getCustomLore());
        for (int i = 0; i < Math.min(lines.size(), 45); i++) {
            String line = lines.get(i);
            ItemStack paper = new ItemStack(Material.PAPER);
            ItemMeta meta = paper.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtil.colorize("&eLine #" + (i + 1)));
                meta.setLore(ColorUtil.colorize(Arrays.asList(
                        "&f" + line,
                        "",
                        "&aLeft-Click: &7Edit line",
                        "&bShift-Left: &7Move Up",
                        "&bShift-Right: &7Move Down",
                        "&cRight-Click: &7Delete line"
                )));
                paper.setItemMeta(meta);
            }
            inventory.setItem(i, paper);
        }

        inventory.setItem(ADD_SLOT, button(Material.EMERALD, "&a&l+ Add Lore Line",
                "&7Click to type a new lore line", "&7Supports &a& &7and &#FF55FFcolors &7+ {price}"));
        inventory.setItem(BACKSPACE_SLOT, button(Material.FEATHER, "&e&l⌫ Backspace",
                "&7Removes the last lore line"));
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

        if (slot == ADD_SLOT) {
            plugin.getChatPromptManager().prompt(player, "Enter new lore line:", input -> {
                lines.add(input);
                item.setCustomLore(lines);
                plugin.getShopManager().saveAllAsync();
                new LoreEditorMenu(plugin, category, itemSlot, item).open(player);
            }, () -> new LoreEditorMenu(plugin, category, itemSlot, item).open(player));
            return;
        }

        if (slot == BACKSPACE_SLOT) {
            if (!lines.isEmpty()) {
                lines.remove(lines.size() - 1);
                item.setCustomLore(lines.isEmpty() ? null : lines);
                plugin.getShopManager().saveAllAsync();
                populate();
            }
            return;
        }

        if (slot == CLEAR_SLOT) {
            item.setCustomLore(null);
            plugin.getShopManager().saveAllAsync();
            populate();
            return;
        }

        if (slot == BACK_SLOT) {
            new ItemEditorMenu(plugin, category, itemSlot, item).open(player);
            return;
        }

        if (slot >= 0 && slot < lines.size()) {
            ClickType click = event.getClick();
            if (click == ClickType.SHIFT_LEFT && slot > 0) {
                Collections.swap(lines, slot, slot - 1);
                item.setCustomLore(lines);
                plugin.getShopManager().saveAllAsync();
                populate();
            } else if (click == ClickType.SHIFT_RIGHT && slot < lines.size() - 1) {
                Collections.swap(lines, slot, slot + 1);
                item.setCustomLore(lines);
                plugin.getShopManager().saveAllAsync();
                populate();
            } else if (click == ClickType.RIGHT) {
                lines.remove(slot);
                item.setCustomLore(lines.isEmpty() ? null : lines);
                plugin.getShopManager().saveAllAsync();
                populate();
            } else if (click == ClickType.LEFT) {
                int idx = slot;
                plugin.getChatPromptManager().prompt(player, "Enter new text for Line #" + (idx + 1) + ":", input -> {
                    lines.set(idx, input);
                    item.setCustomLore(lines);
                    plugin.getShopManager().saveAllAsync();
                    new LoreEditorMenu(plugin, category, itemSlot, item).open(player);
                }, () -> new LoreEditorMenu(plugin, category, itemSlot, item).open(player));
            }
        }
    }
}
