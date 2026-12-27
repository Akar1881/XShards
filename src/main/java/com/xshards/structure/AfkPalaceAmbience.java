package com.xshards.structure;

import com.xshards.XShards;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.EulerAngle;

import java.util.ArrayList;
import java.util.List;

/**
 * Powers the animated flying dark-fantasy crystal guardians, swirling portal/soul
 * particles, and atmospheric sounds inside the Grand Dark Fantasy AFK Citadel.
 */
public class AfkPalaceAmbience {
    private static final int GUARDIAN_COUNT = 8;

    private final XShards plugin;
    private Location center;
    private final List<ArmorStand> guardians = new ArrayList<>();
    private BukkitTask animationTask;
    private double angle = 0.0;
    private int tickCounter = 0;

    public AfkPalaceAmbience(XShards plugin) {
        this.plugin = plugin;
        loadFromConfig();
    }

    public void loadFromConfig() {
        String worldName = plugin.getConfig().getString("afk-palace.world", "");
        if (worldName.isEmpty()) {
            return;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return;
        }
        double x = plugin.getConfig().getDouble("afk-palace.x");
        double y = plugin.getConfig().getDouble("afk-palace.y");
        double z = plugin.getConfig().getDouble("afk-palace.z");
        start(new Location(world, x, y, z));
    }

    public void setAndStart(Location palaceCenter) {
        plugin.getConfig().set("afk-palace.world", palaceCenter.getWorld().getName());
        plugin.getConfig().set("afk-palace.x", palaceCenter.getX());
        plugin.getConfig().set("afk-palace.y", palaceCenter.getY());
        plugin.getConfig().set("afk-palace.z", palaceCenter.getZ());
        plugin.saveConfig();
        start(palaceCenter);
    }

    public void clear() {
        stop();
        plugin.getConfig().set("afk-palace", null);
        plugin.saveConfig();
    }

    public void start(Location palaceCenter) {
        stop();
        this.center = palaceCenter.clone();
        spawnGuardians();

        animationTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (center == null || center.getWorld() == null) {
                    return;
                }
                World world = center.getWorld();
                if (!world.isChunkLoaded(center.getBlockX() >> 4, center.getBlockZ() >> 4)) {
                    return;
                }

                angle += 0.06;
                tickCounter++;

                // 1. Animate orbiting flying crystal guardians
                for (int i = 0; i < guardians.size(); i++) {
                    ArmorStand stand = guardians.get(i);
                    if (stand == null || !stand.isValid()) {
                        continue;
                    }
                    double offset = (2.0 * Math.PI / GUARDIAN_COUNT) * i;
                    double radius = (i % 2 == 0) ? 14.0 : 26.0;
                    double speed = (i % 2 == 0) ? 1.0 : -0.65;
                    double theta = angle * speed + offset;
                    double bob = Math.sin(angle * 2.0 + offset) * 2.2;
                    double height = (i % 2 == 0) ? 14.0 : 22.0;

                    Location target = center.clone().add(
                            Math.cos(theta) * radius,
                            height + bob,
                            Math.sin(theta) * radius
                    );
                    target.setYaw((float) Math.toDegrees(theta));
                    stand.teleport(target);
                    stand.setHeadPose(new EulerAngle(0, theta * 2, 0));

                    if (tickCounter % 2 == 0) {
                        world.spawnParticle(Particle.REVERSE_PORTAL, target.clone().add(0, 1.4, 0), 3, 0.25, 0.25, 0.25, 0.02);
                        world.spawnParticle(Particle.SOUL_FIRE_FLAME, target.clone().add(0, 1.1, 0), 1, 0.1, 0.1, 0.1, 0.01);
                    }
                }

                // 2. Swirling central dark-fantasy vortex particles
                double spiralX = Math.cos(angle * 2.5) * 4.5;
                double spiralZ = Math.sin(angle * 2.5) * 4.5;
                double spiralY = 2.0 + ((tickCounter % 80) * 0.35);
                world.spawnParticle(Particle.DRAGON_BREATH, center.clone().add(spiralX, spiralY, spiralZ), 4, 0.2, 0.2, 0.2, 0.01);
                world.spawnParticle(Particle.DRAGON_BREATH, center.clone().add(-spiralX, spiralY, -spiralZ), 4, 0.2, 0.2, 0.2, 0.01);

                if (tickCounter % 5 == 0) {
                    world.spawnParticle(Particle.END_ROD, center.clone().add(0, 16, 0), 8, 6.0, 6.0, 6.0, 0.02);
                    world.spawnParticle(Particle.PORTAL, center.clone().add(0, 4, 0), 18, 8.0, 3.0, 8.0, 0.5);
                }

                // 3. Subtle dark-fantasy ambient sounds every ~6 seconds for nearby players
                if (tickCounter % 60 == 0) {
                    for (Player p : world.getPlayers()) {
                        if (p.getLocation().distanceSquared(center) <= 60 * 60) {
                            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.35f, 0.7f);
                        }
                    }
                }
                if (tickCounter % 180 == 0) {
                    for (Player p : world.getPlayers()) {
                        if (p.getLocation().distanceSquared(center) <= 60 * 60) {
                            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 0.25f, 0.6f);
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 2L);
    }

    private void spawnGuardians() {
        if (center == null || center.getWorld() == null) {
            return;
        }
        World world = center.getWorld();
        for (int i = 0; i < GUARDIAN_COUNT; i++) {
            ArmorStand stand = (ArmorStand) world.spawnEntity(center.clone().add(0, 15, 0), EntityType.ARMOR_STAND);
            stand.setVisible(false);
            stand.setGravity(false);
            stand.setInvulnerable(true);
            stand.setMarker(true);
            stand.setSmall(false);
            stand.setPersistent(false);
            if (stand.getEquipment() != null) {
                Material helm = (i % 2 == 0) ? Material.AMETHYST_CLUSTER : Material.CRYING_OBSIDIAN;
                stand.getEquipment().setHelmet(new ItemStack(helm));
            }
            guardians.add(stand);
        }
    }

    public void stop() {
        if (animationTask != null) {
            animationTask.cancel();
            animationTask = null;
        }
        for (Entity e : guardians) {
            if (e != null && e.isValid()) {
                e.remove();
            }
        }
        guardians.clear();
    }
}
