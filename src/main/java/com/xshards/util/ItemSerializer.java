package com.xshards.util;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.util.Map;
import java.util.logging.Level;

/**
 * Serializes and deserializes Bukkit {@link ItemStack} instances reliably across
 * 1.17 - 1.21+, with automatic fallback for legacy 1.x serialized maps.
 */
public final class ItemSerializer {
    private ItemSerializer() {
    }

    public static byte[] serialize(ItemStack item) {
        if (item == null) {
            return new byte[0];
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             BukkitObjectOutputStream oos = new BukkitObjectOutputStream(baos)) {
            oos.writeObject(item);
            oos.flush();
            return baos.toByteArray();
        } catch (Exception e) {
            Bukkit.getLogger().log(Level.SEVERE, "[XShards] Failed to serialize ItemStack", e);
            return new byte[0];
        }
    }

    @SuppressWarnings("unchecked")
    public static ItemStack deserialize(byte[] data) {
        if (data == null || data.length == 0) {
            return null;
        }
        // Primary: modern BukkitObjectInputStream format
        try (ByteArrayInputStream bais = new ByteArrayInputStream(data);
             BukkitObjectInputStream ois = new BukkitObjectInputStream(bais)) {
            Object obj = ois.readObject();
            if (obj instanceof ItemStack) {
                return (ItemStack) obj;
            }
            if (obj instanceof Map) {
                return ItemStack.deserialize((Map<String, Object>) obj);
            }
        } catch (Exception ignored) {
            // Fall through to legacy format
        }

        // Fallback: legacy XShards 1.x ObjectInputStream(Map<String, Object>)
        try (ByteArrayInputStream bais = new ByteArrayInputStream(data);
             ObjectInputStream ois = new ObjectInputStream(bais)) {
            Object obj = ois.readObject();
            if (obj instanceof Map) {
                return ItemStack.deserialize((Map<String, Object>) obj);
            }
        } catch (Exception e) {
            Bukkit.getLogger().log(Level.SEVERE, "[XShards] Failed to deserialize ItemStack", e);
        }
        return null;
    }
}
