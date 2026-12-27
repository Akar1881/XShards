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

    // Stock system (-1 = unlimited)
    private int maxStock = -1;
    private int currentStock = -1;
    // Auto-restock (optional, disabled by default)
    private boolean autoRestockEnabled = false;
    private int restockIntervalMinutes = 0;
    private long lastRestockTime = 0L;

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

    public int getMaxStock() {
        return maxStock;
    }

    public void setMaxStock(int maxStock) {
        this.maxStock = maxStock;
        if (maxStock < 0) {
            this.currentStock = -1;
        } else if (this.currentStock < 0 || this.currentStock > maxStock) {
            this.currentStock = maxStock;
        }
    }

    public int getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(int currentStock) {
        this.currentStock = currentStock;
    }

    public boolean isUnlimited() {
        return maxStock < 0;
    }

    public boolean isInStock() {
        return isUnlimited() || currentStock > 0;
    }

    public boolean decrementStock() {
        if (isUnlimited()) {
            return true;
        }
        if (currentStock <= 0) {
            return false;
        }
        currentStock--;
        return true;
    }

    public void restock() {
        if (!isUnlimited()) {
            this.currentStock = this.maxStock;
            this.lastRestockTime = System.currentTimeMillis();
        }
    }

    public boolean isAutoRestockEnabled() {
        return autoRestockEnabled;
    }

    public void setAutoRestockEnabled(boolean autoRestockEnabled) {
        this.autoRestockEnabled = autoRestockEnabled;
        if (autoRestockEnabled && this.lastRestockTime == 0L) {
            this.lastRestockTime = System.currentTimeMillis();
        }
    }

    public int getRestockIntervalMinutes() {
        return restockIntervalMinutes;
    }

    public void setRestockIntervalMinutes(int restockIntervalMinutes) {
        this.restockIntervalMinutes = Math.max(0, restockIntervalMinutes);
        if (this.restockIntervalMinutes > 0 && this.lastRestockTime == 0L) {
            this.lastRestockTime = System.currentTimeMillis();
        }
    }

    public long getLastRestockTime() {
        return lastRestockTime;
    }

    public void setLastRestockTime(long lastRestockTime) {
        this.lastRestockTime = lastRestockTime;
    }

    public boolean needsAutoRestock(long nowMs) {
        if (!autoRestockEnabled || isUnlimited() || restockIntervalMinutes <= 0) {
            return false;
        }
        if (currentStock >= maxStock) {
            return false;
        }
        long intervalMs = restockIntervalMinutes * 60_000L;
        return (nowMs - lastRestockTime) >= intervalMs;
    }
}
