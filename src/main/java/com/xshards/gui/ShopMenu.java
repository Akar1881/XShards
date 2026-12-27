package com.xshards.gui;

import com.xshards.XShards;
import com.xshards.manager.ShopManager;
import com.xshards.model.ShopItem;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Map;

public class ShopMenu extends MenuHolder {
    private final XShards plugin;

    public ShopMenu(XShards plugin) {
        super(plugin.getShopManager().getShopSize(), plugin.getShopManager().getShopTitle());
        this.plugin = plugin;
    }

    @Override
    public void populate() {
        inventory.clear();
        ShopManager shop = plugin.getShopManager();
        for (Map.Entry<Integer, ShopItem> entry : shop.getItems().entrySet()) {
            int slot = entry.getKey();
            if (slot >= 0 && slot < inventory.getSize()) {
                inventory.setItem(slot, shop.buildDisplayItem(entry.getValue()));
            }
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        ShopItem item = plugin.getShopManager().getItem(slot);
        if (item == null) {
            return;
        }

        int required = (int) Math.ceil(item.getPrice());
        if (plugin.getShardManager().getShards(player) < required) {
            plugin.getMessageManager().send(player, "shop.insufficient-shards",
                    "{price}", ShopManager.formatPrice(item.getPrice()));
            return;
        }

        new ConfirmPurchaseMenu(plugin, item).open(player);
    }
}
