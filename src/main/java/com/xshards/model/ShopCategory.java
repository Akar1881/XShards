package com.xshards.model;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents a shop category shown in the main Shard Shop menu.
 * Supports custom size (9-54), custom icon/lore, and optional start/end date scheduling.
 */
public class ShopCategory {
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final String id;
    private String displayName;
    private String title;
    private int slot;
    private int size;
    private ItemStack icon;
    private List<String> lore = new ArrayList<>();
    private String startDate; // Optional: "yyyy-MM-dd" or "yyyy-MM-dd HH:mm"
    private String endDate;   // Optional: "yyyy-MM-dd" or "yyyy-MM-dd HH:mm"
    private final Map<Integer, ShopItem> items = new ConcurrentHashMap<>();

    public ShopCategory(String id, String displayName, int slot, int size, ItemStack icon) {
        this.id = id.toLowerCase();
        this.displayName = displayName;
        this.title = displayName;
        this.slot = slot;
        this.size = normalizeSize(size);
        this.icon = icon != null ? icon.clone() : new ItemStack(Material.CHEST);
    }

    public static int normalizeSize(int size) {
        int clamped = Math.min(54, Math.max(9, size));
        return Math.max(9, (clamped / 9) * 9);
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getTitle() {
        return title != null && !title.isEmpty() ? title : displayName;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getSlot() {
        return slot;
    }

    public void setSlot(int slot) {
        this.slot = slot;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = normalizeSize(size);
    }

    public ItemStack getIcon() {
        return icon.clone();
    }

    public void setIcon(ItemStack icon) {
        if (icon != null && icon.getType() != Material.AIR) {
            this.icon = icon.clone();
        }
    }

    public List<String> getLore() {
        return Collections.unmodifiableList(lore);
    }

    public void setLore(List<String> lore) {
        this.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = (startDate == null || startDate.trim().isEmpty()) ? null : startDate.trim();
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = (endDate == null || endDate.trim().isEmpty()) ? null : endDate.trim();
    }

    public boolean isScheduled() {
        return startDate != null || endDate != null;
    }

    public boolean isActiveNow() {
        LocalDateTime now = LocalDateTime.now();
        if (startDate != null) {
            LocalDateTime start = parseDateTime(startDate, false);
            if (start != null && now.isBefore(start)) {
                return false;
            }
        }
        if (endDate != null) {
            LocalDateTime end = parseDateTime(endDate, true);
            if (end != null && now.isAfter(end)) {
                return false;
            }
        }
        return true;
    }

    private LocalDateTime parseDateTime(String raw, boolean endOfDay) {
        try {
            if (raw.contains(" ")) {
                return LocalDateTime.parse(raw, DATE_TIME_FMT);
            }
            LocalDate d = LocalDate.parse(raw, DATE_FMT);
            return endOfDay ? d.atTime(23, 59, 59) : d.atStartOfDay();
        } catch (Exception e) {
            return null;
        }
    }

    public Map<Integer, ShopItem> getItems() {
        return items;
    }

    public ShopItem getItem(int slot) {
        return items.get(slot);
    }

    public void setItem(int slot, ShopItem item) {
        items.put(slot, item);
    }

    public boolean removeItem(int slot) {
        return items.remove(slot) != null;
    }

    public void restockAll() {
        for (ShopItem item : items.values()) {
            item.restock();
        }
    }
}
