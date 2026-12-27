package com.xshards.structure;

import com.xshards.XShards;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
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
 * Powers the animated flying dark-fantasy crystal guardians, big swirling particles,
 * animated color-shifting dome stained glass, and relaxing repeating ambient music beats
 * inside the Grand Dark Fantasy AFK Citadel.
 */
public class AfkPalaceAmbience {
    private static final int GUARDIAN_COUNT = 12;
    private static final Material[] DOME_COLORS = {
            Material.PURPLE_STAINED_GLASS,
            Material.MAGENTA_STAINED_GLASS,
            Material.BLUE_STAINED_GLASS,
            Material.CYAN_STAINED_GLASS,
            Material.PINK_STAINED_GLASS
    };
    // Relaxing pentatonic dark-fantasy lo-fi melody pitches (float pitch multipliers)
    private static final float[] MELODY_PITCHES = {
            0.707f, 0.841f, 0.944f, 1.059f, 0.944f, 0.841f, 0.707f, 0.630f,
            0.707f, 0.944f, 1.189f, 1.059f, 0.944f, 0.841f, 0.749f, 0.707f
    };

    private final XShards plugin;
    private Location center;
    private final List<ArmorStand> guardians = new ArrayList<>();
    private BukkitTask animationTask;
    private double angle = 0.0;
    private int tickCounter = 0;
    private int musicStep = 0;
    private int domeColorIndex = 0;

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

                angle += 0.055;
                tickCounter++;

                boolean particlesOn = plugin.getConfig().getBoolean("afk-palace.particles-enabled", true);
                boolean musicOn = plugin.getConfig().getBoolean("afk-palace.music-enabled", true);

                // 1. Animate 12 orbiting flying crystal guardians across 3 rings
                for (int i = 0; i < guardians.size(); i++) {
                    ArmorStand stand = guardians.get(i);
                    if (stand == null || !stand.isValid()) {
                        continue;
                    }
                    double offset = (2.0 * Math.PI / GUARDIAN_COUNT) * i;
                    int ring = i % 3;
                    double radius = (ring == 0) ? 12.0 : (ring == 1 ? 24.0 : 36.0);
                    double speed = (ring == 1) ? -0.7 : 0.9;
                    double theta = angle * speed + offset;
                    double bob = Math.sin(angle * 2.0 + offset) * 2.5;
                    double height = (ring == 0) ? 13.0 : (ring == 1 ? 20.0 : 26.0);

                    Location target = center.clone().add(
                            Math.cos(theta) * radius,
                            height + bob,
                            Math.sin(theta) * radius
                    );
                    target.setYaw((float) Math.toDegrees(theta));
                    stand.teleport(target);
                    stand.setHeadPose(new EulerAngle(0, theta * 2, 0));

                    if (particlesOn && tickCounter % 2 == 0) {
                        spawnSafe(world, Particle.REVERSE_PORTAL, target.clone().add(0, 1.4, 0), 5, 0.35, 0.35, 0.35, 0.03);
                        spawnSafe(world, Particle.SOUL_FIRE_FLAME, target.clone().add(0, 1.1, 0), 2, 0.15, 0.15, 0.15, 0.01);
                    }
                }

                // 2. Big Swirling Multi-Helix Vortex Particles around the Central Obelisk
                if (particlesOn) {
                    double spiralY = 2.0 + ((tickCounter % 90) * 0.32);
                    for (int arm = 0; arm < 3; arm++) {
                        double armTheta = angle * 2.4 + (arm * 2.0 * Math.PI / 3.0);
                        double sx = Math.cos(armTheta) * 5.5;
                        double sz = Math.sin(armTheta) * 5.5;
                        spawnSafe(world, Particle.SOUL_FIRE_FLAME, center.clone().add(sx, spiralY, sz), 3, 0.25, 0.25, 0.25, 0.02);
                        spawnSafe(world, Particle.END_ROD, center.clone().add(-sx * 1.4, 30.0 - spiralY * 0.7, -sz * 1.4), 2, 0.2, 0.2, 0.2, 0.01);
                    }
                }

                // Expanding shockwave particle ring every 4 ticks
                if (particlesOn && tickCounter % 4 == 0) {
                    double ringR = 4.0 + ((tickCounter % 60) * 0.65);
                    for (int p = 0; p < 12; p++) {
                        double pt = (2.0 * Math.PI / 12.0) * p + angle;
                        spawnSafe(world, Particle.PORTAL,
                                center.clone().add(Math.cos(pt) * ringR, 3.0, Math.sin(pt) * ringR),
                                3, 0.2, 0.4, 0.2, 0.08);
                    }
                    spawnSafe(world, Particle.END_ROD, center.clone().add(0, 18, 0), 14, 12.0, 8.0, 12.0, 0.02);

                    // Animated particles drifting along the 4 curved staircase borders
                    int step = (tickCounter / 4) % 20 + 1;
                    for (int q = 0; q < 4; q++) {
                        double theta1 = q * (Math.PI / 2.0) + 0.12 + (step * 0.032);
                        double y1 = (step * 0.5) - 1.0;
                        spawnSafe(world, Particle.SOUL_FIRE_FLAME,
                                center.clone().add(Math.cos(theta1) * 28.0, y1, Math.sin(theta1) * 28.0),
                                1, 0.08, 0.08, 0.08, 0.01);
                        spawnSafe(world, Particle.END_ROD,
                                center.clone().add(Math.cos(theta1) * 32.0, y1, Math.sin(theta1) * 32.0),
                                1, 0.08, 0.08, 0.08, 0.01);
                    }
                }

                // 3. Animated Color-Shifting Stained Glass on the Upper Dome Crown (every ~2.5s)
                if (tickCounter % 25 == 0) {
                    animateDomeGlass(world);
                }

                // 4. Relaxing Repeating Ambient Music Beat (every 10 ticks = 0.5s beat)
                if (musicOn && tickCounter % 5 == 0) {
                    playRelaxingBeat(world);
                }
            }
        }.runTaskTimer(plugin, 20L, 2L);
    }

    private void animateDomeGlass(World world) {
        domeColorIndex = (domeColorIndex + 1) % DOME_COLORS.length;
        Material nextColor = DOME_COLORS[domeColorIndex];
        int cx = center.getBlockX();
        int cy = center.getBlockY() - 2; // base floor Y
        int cz = center.getBlockZ();

        // Shift a rotating ring of 24 stained-glass blocks on the upper dome crown (lightweight)
        for (int i = 0; i < 24; i++) {
            double theta = (2.0 * Math.PI / 24.0) * i + (domeColorIndex * 0.26);
            int r = 10 + (domeColorIndex % 3) * 6;
            int bx = cx + (int) Math.round(Math.cos(theta) * r);
            int bz = cz + (int) Math.round(Math.sin(theta) * r);
            int domeY = (int) Math.round(Math.sqrt(Math.max(0, (54 * 54) - (r * r))) * 0.52);
            Block block = world.getBlockAt(bx, cy + 28 + domeY, bz);
            if (block.getType().name().endsWith("_STAINED_GLASS")) {
                block.setType(nextColor, false);
            }
        }
    }

    private void playRelaxingBeat(World world) {
        float melodyPitch = MELODY_PITCHES[musicStep % MELODY_PITCHES.length];
        boolean playBass = (musicStep % 4 == 0);
        boolean playBell = (musicStep % 8 == 0);
        musicStep++;

        for (Player p : world.getPlayers()) {
            if (!p.hasPermission("xshards.afk.nomusic") && p.getLocation().distanceSquared(center) <= 62 * 62) {
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HARP, 0.28f, melodyPitch);
                if (playBass) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.22f, 0.5f);
                }
                if (playBell) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.30f, melodyPitch * 1.5f);
                }
            }
        }
    }

    /**
     * Cross-version safe particle spawner (1.17 - 26.4+).
     * Prevents IllegalArgumentException when a particle requires extra data.
     */
    private void spawnSafe(World world, Particle particle, Location loc, int count,
                           double ox, double oy, double oz, double extra) {
        try {
            if (particle.getDataType() == Void.class) {
                world.spawnParticle(particle, loc, count, ox, oy, oz, extra);
            } else if (particle.getDataType() == Float.class) {
                world.spawnParticle(particle, loc, count, ox, oy, oz, extra, 1.0f);
            }
        } catch (Exception ignored) {
        }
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
                Material helm = (i % 3 == 0) ? Material.AMETHYST_CLUSTER
                        : (i % 3 == 1 ? Material.CRYING_OBSIDIAN : Material.END_ROD);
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
