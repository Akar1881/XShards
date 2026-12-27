package com.xshards.model;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ShopItem {
    private final ItemStack item;
    private double price;
    private String customDisplayName;
    private List<String> customLore;

    public ShopItem(ItemStack item, double price) {
        this.item = item.clone();
        this.price = price;
    }

    public ItemStack getItem() {
        return item.clone();
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getCustomDisplayName() {
        return customDisplayName;
    }

    public void setCustomDisplayName(String customDisplayName) {
        this.customDisplayName = customDisplayName;
    }

    public List<String> getCustomLore() {
        return customLore == null ? Collections.emptyList() : Collections.unmodifiableList(customLore);
    }

    public void setCustomLore(List<String> customLore) {
        this.customLore = customLore == null ? null : new ArrayList<>(customLore);
    }
}
