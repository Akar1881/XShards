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

import java.util.Collections;
import java.util.Map;

public class ConfirmPurchaseMenu extends MenuHolder {
    private static final int CONFIRM_SLOT = 2;
    private static final int PREVIEW_SLOT = 4;
    private static final int CANCEL_SLOT = 6;

    private final XShards plugin;
    private final ShopCategory category;
    private final ShopItem shopItem;

    public ConfirmPurchaseMenu(XShards plugin, ShopCategory category, ShopItem shopItem) {
        super(9, plugin.getShopManager().getConfirmTitle());
        this.plugin = plugin;
        this.category = category;
        this.shopItem = shopItem;
    }

    @Override
    public void populate() {
        ItemStack confirm = new ItemStack(Material.LIME_WOOL);
        ItemMeta confirmMeta = confirm.getItemMeta();
        if (confirmMeta != null) {
            confirmMeta.setDisplayName(ColorUtil.colorize("&a&lConfirm Purchase"));
            confirmMeta.setLore(Collections.singletonList(
                    ColorUtil.colorize("&7Price: &d" + ShopManager.formatPrice(shopItem.getPrice()) + " &fShards")));
            confirm.setItemMeta(confirmMeta);
        }

        ItemStack cancel = new ItemStack(Material.RED_WOOL);
        ItemMeta cancelMeta = cancel.getItemMeta();
        if (cancelMeta != null) {
            cancelMeta.setDisplayName(ColorUtil.colorize("&c&lCancel"));
            cancel.setItemMeta(cancelMeta);
        }

        inventory.setItem(CONFIRM_SLOT, confirm);
        inventory.setItem(PREVIEW_SLOT, plugin.getShopManager().buildDisplayItem(shopItem, false));
        inventory.setItem(CANCEL_SLOT, cancel);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        if (slot == CONFIRM_SLOT) {
            if (!shopItem.isInStock()) {
                player.sendMessage(ColorUtil.colorize("&cThis item is now out of stock!"));
                player.closeInventory();
                return;
            }
            int priceInt = (int) Math.ceil(shopItem.getPrice());
            if (!plugin.getShardManager().removeShards(player, priceInt)) {
                plugin.getMessageManager().send(player, "shop.insufficient-shards",
                        "{price}", ShopManager.formatPrice(shopItem.getPrice()));
                player.closeInventory();
                return;
            }

            if (!shopItem.isUnlimited()) {
                shopItem.decrementStock();
                plugin.getShopManager().saveAllAsync();
            }

            ItemStack reward = shopItem.getItem();
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(reward);
            for (ItemStack leftover : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }

            String itemName = (reward.hasItemMeta() && reward.getItemMeta().hasDisplayName())
                    ? reward.getItemMeta().getDisplayName()
                    : reward.getType().name();

            plugin.getMessageManager().send(player, "shop.purchase-success",
                    "{item}", itemName,
                    "{price}", ShopManager.formatPrice(shopItem.getPrice()));
            new CategoryShopMenu(plugin, category).open(player);
        } else if (slot == CANCEL_SLOT) {
            plugin.getMessageManager().send(player, "shop.purchase-cancelled");
            new CategoryShopMenu(plugin, category).open(player);
        }
    }
}
