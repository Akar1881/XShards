package com.xshards.structure;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generates a colossal, circular Dark Fantasy Obsidian Citadel (110-block diameter,
 * 58 blocks tall) capable of holding 1,000+ players across 3 grand circular tiers,
 * sealed with 8 gothic spires, one-way grand gatehouse, soul-fire braziers,
 * and animated flying crystal guardians + particles + sounds.
 */
public class AfkPalaceBuilder {
    private static final int RADIUS = 54; // 109-block diameter circular fortress
    private static final int BLOCKS_PER_TICK = 6000;

    private final XShards plugin;
    private final Map<UUID, List<SavedBlock>> undoHistory = new ConcurrentHashMap<>();

    public AfkPalaceBuilder(XShards plugin) {
        this.plugin = plugin;
    }

    public void placeInFrontOf(Player player) {
        Location eye = player.getLocation();
        Vector dir = eye.getDirection().setY(0).normalize();
        if (dir.lengthSquared() < 0.01) {
            dir = new Vector(0, 0, 1);
        }

        World world = player.getWorld();
        int cx = (int) Math.floor(eye.getX() + dir.getX() * (RADIUS + 8));
        int cy = (int) Math.floor(eye.getY());
        int cz = (int) Math.floor(eye.getZ() + dir.getZ() * (RADIUS + 8));

        player.sendMessage(ColorUtil.colorize("&5[XShards] &dGenerating Colossal Dark Fantasy AFK Citadel (109x109x58)..."));
        player.sendMessage(ColorUtil.colorize("&7This is huge (fits 1,000+ players) — building smoothly in batches so the server won't lag!"));

        List<BlockOp> plan = buildCitadelPlan(cx, cy, cz);
        List<SavedBlock> backup = new ArrayList<>(plan.size());

        new BukkitRunnable() {
            int index = 0;
            int lastPercent = 0;

            @Override
            public void run() {
                int end = Math.min(index + BLOCKS_PER_TICK, plan.size());
                for (int i = index; i < end; i++) {
                    BlockOp op = plan.get(i);
                    Block b = world.getBlockAt(op.x, op.y, op.z);
                    backup.add(new SavedBlock(op.x, op.y, op.z, b.getBlockData().clone()));
                    b.setType(op.material, false);
                    if (op.slabType != null && b.getBlockData() instanceof Slab) {
                        Slab slab = (Slab) b.getBlockData();
                        slab.setType(op.slabType);
                        b.setBlockData(slab, false);
                    }
                }
                index = end;
                int percent = (int) ((index * 100L) / Math.max(1, plan.size()));
                if (percent >= lastPercent + 20 && percent < 100) {
                    lastPercent = (percent / 20) * 20;
                    if (player.isOnline()) {
                        player.sendMessage(ColorUtil.colorize("&5[XShards] &7Constructing Dark Citadel... &d" + lastPercent + "%"));
                    }
                }
                if (index >= plan.size()) {
                    undoHistory.put(player.getUniqueId(), backup);
                    Location centerLoc = new Location(world, cx + 0.5, cy + 2, cz + 0.5);
                    plugin.getAfkPalaceAmbience().setAndStart(centerLoc);

                    if (player.isOnline()) {
                        int spawnY = cy + 2;
                        player.sendMessage(ColorUtil.colorize("&d&l✔ Colossal Dark Fantasy AFK Citadel Complete!"));
                        player.sendMessage(ColorUtil.colorize("&eCenter Ritual Altar: &fX: &b" + cx + " &fY: &b" + spawnY + " &fZ: &b" + cz));
                        player.sendMessage(ColorUtil.colorize("&7Run &e/tp " + cx + " " + spawnY + " " + cz + " &7and then &a/setafk &7to bind AFK spawn!"));
                        player.sendMessage(ColorUtil.colorize("&8(Flying crystal guardians, swirling particles & ambient sounds are now active!)"));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    public boolean undo(Player player) {
        List<SavedBlock> backup = undoHistory.remove(player.getUniqueId());
        if (backup == null || backup.isEmpty()) {
            return false;
        }
        plugin.getAfkPalaceAmbience().clear();
        World world = player.getWorld();
        player.sendMessage(ColorUtil.colorize("&5[XShards] &eUndoing Dark Citadel placement..."));
        new BukkitRunnable() {
            int index = backup.size() - 1;

            @Override
            public void run() {
                int count = 0;
                while (index >= 0 && count < BLOCKS_PER_TICK) {
                    SavedBlock sb = backup.get(index--);
                    world.getBlockAt(sb.x, sb.y, sb.z).setBlockData(sb.data, false);
                    count++;
                }
                if (index < 0) {
                    if (player.isOnline()) {
                        player.sendMessage(ColorUtil.colorize("&aDark Citadel undo complete."));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
        return true;
    }

    private List<BlockOp> buildCitadelPlan(int cx, int cy, int cz) {
        List<BlockOp> ops = new ArrayList<>(350_000);

        // 1. Circular Fortress Foundation, Main Floor, Sealed Outer Walls & 2 Upper Circular Galleries
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > RADIUS + 0.5) continue;

                // Heavy dark foundation
                ops.add(new BlockOp(cx + dx, cy - 2, cz + dz, Material.OBSIDIAN));
                ops.add(new BlockOp(cx + dx, cy - 1, cz + dz, Material.DEEPSLATE_BRICKS));

                // Ornate Circular Dark-Fantasy Floor at y = cy
                Material floor = Material.POLISHED_BLACKSTONE_BRICKS;
                if (dist >= RADIUS - 2.0) {
                    floor = Material.OBSIDIAN;
                } else if (Math.abs(dist - 38) < 1.2 || Math.abs(dist - 22) < 1.2 || Math.abs(dist - 9) < 1.0) {
                    floor = Material.GILDED_BLACKSTONE;
                } else if (Math.abs(dx) <= 3 || Math.abs(dz) <= 3) {
                    // Grand crimson/purple ritual avenues
                    floor = (Math.abs(dx) == 3 || Math.abs(dz) == 3)
                            ? Material.CRYING_OBSIDIAN
                            : Material.PURPLE_CONCRETE;
                } else if (((dx + dz) & 7) == 0 && ((dx - dz) & 7) == 0) {
                    floor = Material.SEA_LANTERN;
                } else if ((Math.floorDiv(dx, 5) + Math.floorDiv(dz, 5)) % 2 == 0) {
                    floor = Material.DEEPSLATE_TILES;
                }
                ops.add(new BlockOp(cx + dx, cy, cz + dz, floor));

                // Clear interior air up to y = cy + 28
                if (dist < RADIUS - 1.5) {
                    for (int y = 1; y <= 28; y++) {
                        ops.add(new BlockOp(cx + dx, cy + y, cz + dz, Material.AIR));
                    }
                }

                // Sealed Outer Fortress Wall (radius RADIUS-1.5 .. RADIUS+0.5, height 1..28)
                // NO WAY OUT: solid obsidian/blackstone + stained glass windows, only 1 grand sealed gate on South (dz > 0, |dx| <= 4)
                if (dist >= RADIUS - 1.5) {
                    boolean isOneWayGate = (dz > 0 && Math.abs(dx) <= 4);
                    double ang = Math.atan2(dz, dx);
                    boolean isWindow = Math.abs(Math.sin(ang * 16)) < 0.28;

                    for (int y = 1; y <= 28; y++) {
                        Material wall;
                        if (isOneWayGate && y <= 10) {
                            // One-way dark-fantasy portcullis barrier (iron bars + crying obsidian frame)
                            wall = (y == 10 || Math.abs(dx) == 4) ? Material.CRYING_OBSIDIAN : Material.IRON_BARS;
                        } else if (y == 1 || y == 12 || y == 24 || y == 28) {
                            wall = Material.GILDED_BLACKSTONE;
                        } else if (isWindow && y >= 4 && y <= 22 && y != 12) {
                            wall = (y % 2 == 0) ? Material.PURPLE_STAINED_GLASS : Material.MAGENTA_STAINED_GLASS;
                        } else {
                            wall = (y % 4 == 0) ? Material.OBSIDIAN : Material.POLISHED_BLACKSTONE_BRICKS;
                        }
                        ops.add(new BlockOp(cx + dx, cy + y, cz + dz, wall));
                    }
                    // Battlement crenellations on top
                    if (((dx + dz) & 1) == 0) {
                        ops.add(new BlockOp(cx + dx, cy + 29, cz + dz, Material.BLACKSTONE_WALL));
                    }
                }

                // 2nd Floor Circular Gallery (y = cy + 10, ring radius 32..52)
                if (dist >= 32 && dist < RADIUS - 1.5) {
                    Material g2 = (dist < 33.2) ? Material.GILDED_BLACKSTONE : Material.CRIMSON_PLANKS;
                    ops.add(new BlockOp(cx + dx, cy + 10, cz + dz, g2));
                    if (dist < 33.2) {
                        ops.add(new BlockOp(cx + dx, cy + 11, cz + dz,
                                (((dx + dz) & 3) == 0) ? Material.SOUL_LANTERN : Material.NETHER_BRICK_FENCE));
                    }
                }

                // 3rd Floor Circular Gallery (y = cy + 20, ring radius 40..52)
                if (dist >= 40 && dist < RADIUS - 1.5) {
                    Material g3 = (dist < 41.2) ? Material.CRYING_OBSIDIAN : Material.DEEPSLATE_TILES;
                    ops.add(new BlockOp(cx + dx, cy + 20, cz + dz, g3));
                    if (dist < 41.2) {
                        ops.add(new BlockOp(cx + dx, cy + 21, cz + dz,
                                (((dx + dz) & 3) == 0) ? Material.SOUL_LANTERN : Material.NETHER_BRICK_FENCE));
                    }
                }
            }
        }

        // 2. Massive Gothic Cathedral Dome (radius 54, rising from cy+28 to cy+56)
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > RADIUS + 0.5) continue;
                int domeY = (int) Math.round(Math.sqrt(Math.max(0, (RADIUS * RADIUS) - (dist * dist))) * 0.52);
                int y = cy + 28 + domeY;
                double ang = Math.atan2(dz, dx);
                boolean isRib = Math.abs(Math.sin(ang * 8)) < 0.08;
                Material domeMat;
                if (dist < 5) {
                    domeMat = Material.AMETHYST_BLOCK;
                } else if (isRib) {
                    domeMat = Material.OBSIDIAN;
                } else if (domeY % 5 == 0) {
                    domeMat = Material.GILDED_BLACKSTONE;
                } else {
                    domeMat = ((dx + dz) % 2 == 0) ? Material.PURPLE_STAINED_GLASS : Material.BLACK_STAINED_GLASS;
                }
                ops.add(new BlockOp(cx + dx, y, cz + dz, domeMat));
            }
        }

        // 3. Eight Colossal Gothic Spire Towers around the Perimeter (rising to cy+58)
        for (int i = 0; i < 8; i++) {
            double theta = (Math.PI / 4.0) * i;
            int tx = cx + (int) Math.round(Math.cos(theta) * (RADIUS - 2));
            int tz = cz + (int) Math.round(Math.sin(theta) * (RADIUS - 2));

            for (int y = 1; y <= 44; y++) {
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        double d = Math.hypot(dx, dz);
                        if (d >= 3.2 && d <= 4.3) {
                            Material tMat = (y % 10 == 0) ? Material.GILDED_BLACKSTONE
                                    : (Math.abs(dx) <= 1 && y > 28 && y < 42) ? Material.PURPLE_STAINED_GLASS
                                    : Material.POLISHED_BLACKSTONE_BRICKS;
                            ops.add(new BlockOp(tx + dx, cy + y, tz + dz, tMat));
                        }
                    }
                }
            }
            // Jagged Dark-Fantasy Spire Crown (cy+45 .. cy+58)
            for (int h = 0; h <= 13; h++) {
                int r = Math.max(0, 4 - (h / 3));
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) == r || Math.abs(dz) == r) {
                            Material sMat = (h >= 12) ? Material.AMETHYST_BLOCK
                                    : (h % 3 == 0 ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN);
                            ops.add(new BlockOp(tx + dx, cy + 45 + h, tz + dz, sMat));
                        }
                    }
                }
            }
        }

        // 4. Inner Ring of Soul-Fire Braziers (skipping the 4 cardinal avenues!), Columns & Chandeliers
        for (int i = 0; i < 16; i++) {
            double theta = (Math.PI / 8.0) * i;
            if (i % 4 != 0) {
                int bx = cx + (int) Math.round(Math.cos(theta) * 20);
                int bz = cz + (int) Math.round(Math.sin(theta) * 20);
                ops.add(new BlockOp(bx, cy + 1, bz, Material.GILDED_BLACKSTONE));
                ops.add(new BlockOp(bx, cy + 2, bz, Material.SOUL_SOIL));
                ops.add(new BlockOp(bx, cy + 3, bz, Material.SOUL_FIRE));
            }

            // Glowing amethyst crystal spikes erupting around the outer floor ring
            int ax = cx + (int) Math.round(Math.cos(theta) * 26);
            int az = cz + (int) Math.round(Math.sin(theta) * 26);
            for (int sy = 1; sy <= 5; sy++) {
                ops.add(new BlockOp(ax, cy + sy, az, sy == 5 ? Material.AMETHYST_CLUSTER : Material.AMETHYST_BLOCK));
            }

            if (i % 2 == 0) {
                int px = cx + (int) Math.round(Math.cos(theta) * 31);
                int pz = cz + (int) Math.round(Math.sin(theta) * 31);
                for (int y = 1; y <= 28; y++) {
                    ops.add(new BlockOp(px, cy + y, pz,
                            (y % 9 == 0) ? Material.CRYING_OBSIDIAN : Material.POLISHED_BLACKSTONE_BRICKS));
                }
                // Hanging soul-lantern chandelier suspended from dome
                int chX = cx + (int) Math.round(Math.cos(theta) * 16);
                int chZ = cz + (int) Math.round(Math.sin(theta) * 16);
                for (int cyChain = 26; cyChain <= 36; cyChain++) {
                    ops.add(new BlockOp(chX, cy + cyChain, chZ, Material.CHAIN));
                }
                ops.add(new BlockOp(chX, cy + 25, chZ, Material.GILDED_BLACKSTONE));
                ops.add(new BlockOp(chX + 1, cy + 25, chZ, Material.SOUL_LANTERN));
                ops.add(new BlockOp(chX - 1, cy + 25, chZ, Material.SOUL_LANTERN));
                ops.add(new BlockOp(chX, cy + 25, chZ + 1, Material.SOUL_LANTERN));
                ops.add(new BlockOp(chX, cy + 25, chZ - 1, Material.SOUL_LANTERN));
            }
        }

        // 5. Four Graceful Curved Half-Slab Staircases (Hypixel SkyBlock Style) on Floor 1->2 and Floor 2->3
        for (int q = 0; q < 4; q++) {
            double baseAngle = q * (Math.PI / 2.0) + 0.12;

            // Floor 1 (cy) -> Floor 2 (cy+10): 20 half-steps curving along radius 29..32
            for (int halfStep = 1; halfStep <= 20; halfStep++) {
                double theta = baseAngle + (halfStep * 0.032);
                int y = cy + (halfStep + 1) / 2;
                Slab.Type slabType = (halfStep % 2 == 1) ? Slab.Type.BOTTOM : Slab.Type.TOP;
                for (int rOff = -2; rOff <= 2; rOff++) {
                    double r = 30.0 + rOff;
                    int sx = cx + (int) Math.round(Math.cos(theta) * r);
                    int sz = cz + (int) Math.round(Math.sin(theta) * r);
                    if (Math.abs(rOff) == 2) {
                        ops.add(new BlockOp(sx, y, sz, Material.GILDED_BLACKSTONE));
                    } else {
                        ops.add(new BlockOp(sx, y, sz, Material.POLISHED_BLACKSTONE_BRICK_SLAB, slabType));
                    }
                    for (int h = 1; h <= 4; h++) {
                        ops.add(new BlockOp(sx, y + h, sz, Material.AIR));
                    }
                }
            }

            // Floor 2 (cy+10) -> Floor 3 (cy+20): 20 half-steps curving along radius 37..40
            for (int halfStep = 1; halfStep <= 20; halfStep++) {
                double theta = baseAngle + (halfStep * 0.028);
                int y = cy + 10 + (halfStep + 1) / 2;
                Slab.Type slabType = (halfStep % 2 == 1) ? Slab.Type.BOTTOM : Slab.Type.TOP;
                for (int rOff = -2; rOff <= 2; rOff++) {
                    double r = 38.0 + rOff;
                    int sx = cx + (int) Math.round(Math.cos(theta) * r);
                    int sz = cz + (int) Math.round(Math.sin(theta) * r);
                    if (Math.abs(rOff) == 2) {
                        ops.add(new BlockOp(sx, y, sz, Material.CRYING_OBSIDIAN));
                    } else {
                        ops.add(new BlockOp(sx, y, sz, Material.POLISHED_BLACKSTONE_BRICK_SLAB, slabType));
                    }
                    for (int h = 1; h <= 4; h++) {
                        ops.add(new BlockOp(sx, y + h, sz, Material.AIR));
                    }
                }
            }
        }

        // 6. Grand Central Dark-Crystal Ritual Altar (at cx, cy+2, cz) + Floating Shard Obelisk
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 6.2) {
                    ops.add(new BlockOp(cx + dx, cy + 1, cz + dz,
                            d > 4.8 ? Material.GILDED_BLACKSTONE
                                    : d > 2.5 ? Material.CRYING_OBSIDIAN : Material.AMETHYST_BLOCK));
                }
            }
        }
        ops.add(new BlockOp(cx, cy + 1, cz, Material.SEA_LANTERN));

        // Colossal Floating Dark Shard Obelisk hovering at cy + 12 .. cy + 26
        for (int dy = -7; dy <= 7; dy++) {
            int r = Math.max(0, 3 - Math.abs(dy) / 2);
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= r + 1) {
                        Material oMat = (dx == 0 && dz == 0) ? Material.SEA_LANTERN
                                : (Math.abs(dy) % 2 == 0 ? Material.AMETHYST_BLOCK : Material.CRYING_OBSIDIAN);
                        ops.add(new BlockOp(cx + dx, cy + 19 + dy, cz + dz, oMat));
                    }
                }
            }
        }

        return ops;
    }

    private static class BlockOp {
        final int x, y, z;
        final Material material;
        final Slab.Type slabType;

        BlockOp(int x, int y, int z, Material material) {
            this(x, y, z, material, null);
        }

        BlockOp(int x, int y, int z, Material material, Slab.Type slabType) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.material = material;
            this.slabType = slabType;
        }
    }

    private static class SavedBlock {
        final int x, y, z;
        final BlockData data;

        SavedBlock(int x, int y, int z, BlockData data) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.data = data;
        }
    }
}
