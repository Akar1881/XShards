package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.manager.ShopManager;
import com.xshards.model.ShopCategory;
import com.xshards.model.ShopItem;
import com.xshards.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Bulk purchase GUI opened by Right-Clicking an item in {@link CategoryShopMenu}.
 * Enforces limited stock caps cleanly and delivers exact untouched custom items.
 */
public class BulkBuyMenu extends MenuHolder {
    private static final int MINUS_64 = 9;
    private static final int MINUS_10 = 10;
    private static final int MINUS_1 = 11;
    private static final int PREVIEW_SLOT = 13;
    private static final int PLUS_1 = 15;
    private static final int PLUS_10 = 16;
    private static final int PLUS_64 = 17;
    private static final int CANCEL_SLOT = 21;
    private static final int CONFIRM_SLOT = 23;

    private final XShards plugin;
    private final ShopCategory category;
    private final ShopItem shopItem;
    private int quantity = 1;

    public BulkBuyMenu(XShards plugin, ShopCategory category, ShopItem shopItem) {
        super(27, ColorUtil.colorize("&6&lShop - Buy Multiple"));
        this.plugin = plugin;
        this.category = category;
        this.shopItem = shopItem;
    }

    @Override
    public void populate() {
        inventory.clear();

        inventory.setItem(MINUS_64, adjustButton(Material.RED_STAINED_GLASS_PANE, "&c-64", 64));
        inventory.setItem(MINUS_10, adjustButton(Material.RED_STAINED_GLASS_PANE, "&c-10", 10));
        inventory.setItem(MINUS_1, adjustButton(Material.RED_STAINED_GLASS_PANE, "&c-1", 1));

        inventory.setItem(PLUS_1, adjustButton(Material.LIME_STAINED_GLASS_PANE, "&a+1", 1));
        inventory.setItem(PLUS_10, adjustButton(Material.LIME_STAINED_GLASS_PANE, "&a+10", 10));
        inventory.setItem(PLUS_64, adjustButton(Material.LIME_STAINED_GLASS_PANE, "&a+64", 64));

        // Center preview
        ItemStack preview = plugin.getShopManager().buildDisplayItem(shopItem, false);
        preview.setAmount(Math.min(64, Math.max(1, quantity)));
        ItemMeta pm = preview.getItemMeta();
        if (pm != null) {
            List<String> lore = pm.hasLore() && pm.getLore() != null ? new ArrayList<>(pm.getLore()) : new ArrayList<>();
            lore.add("");
            lore.add(ColorUtil.colorize("&eQuantity: &f" + quantity + "x"));
            lore.add(ColorUtil.colorize("&eTotal Cost: &d" + ShopManager.formatPrice(shopItem.getPrice() * quantity) + " &fShards"));
            pm.setLore(lore);
            preview.setItemMeta(pm);
        }
        inventory.setItem(PREVIEW_SLOT, preview);

        // Cancel & Confirm
        ItemStack cancel = new ItemStack(Material.RED_WOOL);
        ItemMeta cm = cancel.getItemMeta();
        if (cm != null) {
            cm.setDisplayName(ColorUtil.colorize("&c&lCancel"));
            cancel.setItemMeta(cm);
        }
        inventory.setItem(CANCEL_SLOT, cancel);

        double totalPrice = shopItem.getPrice() * quantity;
        ItemStack confirm = new ItemStack(Material.LIME_WOOL);
        ItemMeta cfm = confirm.getItemMeta();
        if (cfm != null) {
            cfm.setDisplayName(ColorUtil.colorize("&a&lConfirm Purchase (" + quantity + "x)"));
            cfm.setLore(ColorUtil.colorize(Arrays.asList(
                    "&7Total Price: &d" + ShopManager.formatPrice(totalPrice) + " &fShards")));
            confirm.setItemMeta(cfm);
        }
        inventory.setItem(CONFIRM_SLOT, confirm);
    }

    private ItemStack adjustButton(Material mat, String name, int visualAmount) {
        ItemStack stack = new ItemStack(mat, Math.min(64, Math.max(1, visualAmount)));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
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

        if (slot == MINUS_64) {
            quantity = Math.max(1, quantity - 64);
            populate();
            return;
        }
        if (slot == MINUS_10) {
            quantity = Math.max(1, quantity - 10);
            populate();
            return;
        }
        if (slot == MINUS_1) {
            quantity = Math.max(1, quantity - 1);
            populate();
            return;
        }
        if (slot == PLUS_1 || slot == PLUS_10 || slot == PLUS_64) {
            int delta = (slot == PLUS_1) ? 1 : (slot == PLUS_10 ? 10 : 64);
            int maxAllowed = shopItem.isUnlimited() ? 2304 : shopItem.getCurrentStock();
            if (maxAllowed <= 0) {
                player.sendMessage(ColorUtil.colorize("&cThis item is out of stock!"));
                return;
            }
            if (quantity + delta > maxAllowed) {
                quantity = maxAllowed;
                player.sendMessage(ColorUtil.colorize("&cMax is &e" + maxAllowed + " &cin stock — you can't buy more!"));
            } else {
                quantity += delta;
            }
            populate();
            return;
        }
        if (slot == CANCEL_SLOT) {
            new CategoryShopMenu(plugin, category).open(player);
            return;
        }
        if (slot == CONFIRM_SLOT) {
            if (!shopItem.isUnlimited() && shopItem.getCurrentStock() < quantity) {
                int avail = shopItem.getCurrentStock();
                player.sendMessage(ColorUtil.colorize("&cMax is &e" + avail + " &cin stock — you can't buy more!"));
                quantity = Math.max(1, avail);
                populate();
                return;
            }
            int totalCost = (int) Math.ceil(shopItem.getPrice() * quantity);
            if (!plugin.getShardManager().removeShards(player, totalCost)) {
                plugin.getMessageManager().send(player, "shop.insufficient-shards",
                        "{price}", ShopManager.formatPrice(shopItem.getPrice() * quantity));
                return;
            }
            if (!shopItem.isUnlimited()) {
                shopItem.setCurrentStock(shopItem.getCurrentStock() - quantity);
                plugin.getShopManager().saveAllAsync();
            }

            ItemStack base = shopItem.getItem();
            for (int i = 0; i < quantity; i++) {
                Map<Integer, ItemStack> overflow = player.getInventory().addItem(base.clone());
                for (ItemStack leftover : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                }
            }

            String itemName = (base.hasItemMeta() && base.getItemMeta().hasDisplayName())
                    ? base.getItemMeta().getDisplayName()
                    : base.getType().name();
            plugin.getMessageManager().send(player, "shop.purchase-success",
                    "{item}", quantity + "x " + itemName,
                    "{price}", ShopManager.formatPrice(shopItem.getPrice() * quantity));
            new CategoryShopMenu(plugin, category).open(player);
        }
    }
}
