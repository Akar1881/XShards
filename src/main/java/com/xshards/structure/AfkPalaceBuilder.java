package com.xshards.structure;

import com.xshards.XShards;
import com.xshards.util.ColorUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Procedurally generates a massive, highly decorated 65x65x34 Grand AFK Palace Mansion
 * right in front of the admin in lag-free tick batches, with undo support.
 */
public class AfkPalaceBuilder {
    private static final int HALF = 32; // 65x65 footprint
    private static final int BLOCKS_PER_TICK = 4500;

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

        // Place center 38 blocks in front of the player so the palace entrance opens right before them
        World world = player.getWorld();
        int cx = (int) Math.floor(eye.getX() + dir.getX() * 38);
        int cy = (int) Math.floor(eye.getY());
        int cz = (int) Math.floor(eye.getZ() + dir.getZ() * 38);

        player.sendMessage(ColorUtil.colorize("&6[XShards] &eGenerating Grand AFK Palace Mansion (65x65x34)..."));
        List<BlockOp> plan = buildPalacePlan(cx, cy, cz);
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
                }
                index = end;
                int percent = (int) ((index * 100L) / Math.max(1, plan.size()));
                if (percent >= lastPercent + 25 && percent < 100) {
                    lastPercent = (percent / 25) * 25;
                    if (player.isOnline()) {
                        player.sendMessage(ColorUtil.colorize("&6[XShards] &7Building AFK Palace... &e" + lastPercent + "%"));
                    }
                }
                if (index >= plan.size()) {
                    undoHistory.put(player.getUniqueId(), backup);
                    if (player.isOnline()) {
                        int spawnY = cy + 2;
                        player.sendMessage(ColorUtil.colorize("&a&l✔ Grand AFK Palace Mansion complete!"));
                        player.sendMessage(ColorUtil.colorize("&eCenter Podium Coordinates: &fX: &b" + cx + " &fY: &b" + spawnY + " &fZ: &b" + cz));
                        player.sendMessage(ColorUtil.colorize("&7Run &e/tp " + cx + " " + spawnY + " " + cz + " &7and then &a/setafk &7to set the AFK spawn!"));
                        player.sendMessage(ColorUtil.colorize("&8(Tip: Run /xshards place undo if you want to remove it)"));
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
        World world = player.getWorld();
        player.sendMessage(ColorUtil.colorize("&6[XShards] &eUndoing AFK Palace placement..."));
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
                        player.sendMessage(ColorUtil.colorize("&aAFK Palace undo complete."));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
        return true;
    }

    private List<BlockOp> buildPalacePlan(int cx, int cy, int cz) {
        List<BlockOp> ops = new ArrayList<>(120_000);

        // 1. Clear interior volume & build grand foundation (y = cy-2 .. cy)
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                int ax = Math.abs(dx);
                int az = Math.abs(dz);
                double dist = Math.hypot(dx, dz);

                // Solid foundation
                ops.add(new BlockOp(cx + dx, cy - 2, cz + dz, Material.DEEPSLATE_BRICKS));
                ops.add(new BlockOp(cx + dx, cy - 1, cz + dz, Material.POLISHED_DEEPSLATE));

                // Ornate main floor at y = cy
                Material floor = Material.SMOOTH_QUARTZ;
                if (ax == HALF || az == HALF || ax == HALF - 1 || az == HALF - 1) {
                    floor = Material.POLISHED_DEEPSLATE;
                } else if (ax == HALF - 2 || az == HALF - 2) {
                    floor = Material.GOLD_BLOCK;
                } else if (dist <= 6.5 && dist >= 5.2) {
                    floor = Material.SEA_LANTERN;
                } else if (dist < 5.2) {
                    floor = Material.CALCITE;
                } else if (ax <= 3 || az <= 3) {
                    // Grand royal purple carpet aisles
                    floor = (ax == 3 || az == 3) ? Material.GOLD_BLOCK : Material.PURPLE_WOOL;
                } else if ((dx + dz) % 6 == 0 && (dx - dz) % 6 == 0) {
                    floor = Material.SEA_LANTERN;
                } else if ((Math.floorDiv(dx, 4) + Math.floorDiv(dz, 4)) % 2 == 0) {
                    floor = Material.QUARTZ_BRICKS;
                }
                ops.add(new BlockOp(cx + dx, cy, cz + dz, floor));

                // Clear air up to y = cy + 22 inside walls
                for (int y = 1; y <= 22; y++) {
                    ops.add(new BlockOp(cx + dx, cy + y, cz + dz, Material.AIR));
                }
            }
        }

        // 2. Outer Mansion Walls (y = cy+1 .. cy+18) with tall stained-glass arched windows
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                int ax = Math.abs(dx);
                int az = Math.abs(dz);
                if (ax != HALF && az != HALF) continue;

                boolean isEntrance = (ax <= 4 || az <= 4);
                boolean isWindowCol = ((ax == HALF ? az : ax) % 6 == 0 || (ax == HALF ? az : ax) % 6 == 1);

                for (int y = 1; y <= 18; y++) {
                    if (isEntrance && y <= 8) {
                        continue; // Grand open arched doorways on all 4 cardinal sides
                    }
                    Material mat;
                    if (y == 1 || y == 9 || y == 18) {
                        mat = Material.POLISHED_DEEPSLATE;
                    } else if (y == 17) {
                        mat = Material.GOLD_BLOCK;
                    } else if (isWindowCol && y >= 3 && y <= 15 && y != 9) {
                        mat = (y % 2 == 0) ? Material.PURPLE_STAINED_GLASS : Material.MAGENTA_STAINED_GLASS;
                    } else if ((ax == HALF ? az : ax) % 6 == 3) {
                        mat = Material.QUARTZ_PILLAR;
                    } else {
                        mat = Material.SMOOTH_QUARTZ;
                    }
                    ops.add(new BlockOp(cx + dx, cy + y, cz + dz, mat));
                }
            }
        }

        // 3. Second-Floor Wrap-Around Mezzanine Balcony (y = cy+9, ring from 18..31)
        for (int dx = -HALF + 1; dx <= HALF - 1; dx++) {
            for (int dz = -HALF + 1; dz <= HALF - 1; dz++) {
                int ax = Math.abs(dx);
                int az = Math.abs(dz);
                if (ax < 18 && az < 18) continue;

                Material balFloor = (ax == 18 || az == 18) ? Material.GOLD_BLOCK : Material.DARK_OAK_PLANKS;
                ops.add(new BlockOp(cx + dx, cy + 9, cz + dz, balFloor));

                if (ax == 18 || az == 18) {
                    ops.add(new BlockOp(cx + dx, cy + 10, cz + dz,
                            ((dx + dz) % 4 == 0) ? Material.LANTERN : Material.DARK_OAK_FENCE));
                }
            }
        }

        // 4. Grand Colonnade Pillars + Hanging Chandeliers
        int[] pillarCoords = {-24, -18, -10, 10, 18, 24};
        for (int px : pillarCoords) {
            for (int pz : pillarCoords) {
                if (Math.abs(px) == 10 && Math.abs(pz) == 10) continue;
                for (int y = 1; y <= 18; y++) {
                    Material pMat = (y == 1 || y == 9 || y == 18) ? Material.GOLD_BLOCK : Material.QUARTZ_PILLAR;
                    ops.add(new BlockOp(cx + px, cy + y, cz + pz, pMat));
                }
            }
        }

        // 5. Roof Deck & Central Stained-Glass Rotunda Dome (radius 18, rising to cy+34)
        for (int dx = -HALF; dx <= HALF; dx++) {
            for (int dz = -HALF; dz <= HALF; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > 17.5) {
                    Material roof = (Math.abs(dx) == HALF || Math.abs(dz) == HALF)
                            ? Material.DARK_PRISMARINE
                            : Material.DEEPSLATE_TILES;
                    ops.add(new BlockOp(cx + dx, cy + 19, cz + dz, roof));
                }
            }
        }
        int domeR = 17;
        for (int dx = -domeR; dx <= domeR; dx++) {
            for (int dz = -domeR; dz <= domeR; dz++) {
                for (int dy = 0; dy <= domeR; dy++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d >= domeR - 0.8 && d <= domeR + 0.4) {
                        Material domeMat;
                        if (dx == 0 || dz == 0 || dy == 0) {
                            domeMat = Material.GOLD_BLOCK;
                        } else if (dy > domeR - 3) {
                            domeMat = Material.SEA_LANTERN;
                        } else {
                            domeMat = ((dx + dz) % 2 == 0) ? Material.PURPLE_STAINED_GLASS : Material.WHITE_STAINED_GLASS;
                        }
                        ops.add(new BlockOp(cx + dx, cy + 18 + dy, cz + dz, domeMat));
                    }
                }
            }
        }

        // 6. Four Grand Corner Towers (rising to cy+30)
        int[] corners = {-HALF + 3, HALF - 3};
        for (int tx : corners) {
            for (int tz : corners) {
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        int ax = Math.abs(dx);
                        int az = Math.abs(dz);
                        if (ax != 4 && az != 4) continue;
                        for (int y = 19; y <= 26; y++) {
                            Material tMat = (y == 26) ? Material.GOLD_BLOCK
                                    : (ax == 0 || az == 0) ? Material.PURPLE_STAINED_GLASS : Material.DEEPSLATE_BRICKS;
                            ops.add(new BlockOp(cx + tx + dx, cy + y, cz + tz + dz, tMat));
                        }
                    }
                }
                // Pyramid spire
                for (int layer = 0; layer <= 4; layer++) {
                    int r = 4 - layer;
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.abs(dx) == r || Math.abs(dz) == r) {
                                Material spire = (layer == 4) ? Material.SEA_LANTERN
                                        : (layer % 2 == 0 ? Material.DARK_PRISMARINE : Material.AMETHYST_BLOCK);
                                ops.add(new BlockOp(cx + tx + dx, cy + 27 + layer, cz + tz + dz, spire));
                            }
                        }
                    }
                }
            }
        }

        // 7. Indoor Botanical Gardens (4 lush planters in quadrants)
        int[] gardenPos = {-14, 14};
        for (int gx : gardenPos) {
            for (int gz : gardenPos) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        ops.add(new BlockOp(cx + gx + dx, cy + 1, cz + gz + dz,
                                border ? Material.QUARTZ_BRICKS : Material.GRASS_BLOCK));
                        if (!border && (dx != 0 || dz != 0)) {
                            ops.add(new BlockOp(cx + gx + dx, cy + 2, cz + gz + dz,
                                    ((dx + dz) % 2 == 0) ? Material.FLOWERING_AZALEA : Material.BLUE_ORCHID));
                        }
                    }
                }
                // Decorative indoor tree
                for (int ty = 2; ty <= 5; ty++) {
                    ops.add(new BlockOp(cx + gx, cy + ty, cz + gz, Material.DARK_OAK_LOG));
                }
                for (int lx = -2; lx <= 2; lx++) {
                    for (int lz = -2; lz <= 2; lz++) {
                        for (int ly = 5; ly <= 7; ly++) {
                            if (Math.abs(lx) + Math.abs(lz) + (ly - 5) <= 3) {
                                ops.add(new BlockOp(cx + gx + lx, cy + ly, cz + gz + lz, Material.FLOWERING_AZALEA_LEAVES));
                            }
                        }
                    }
                }
            }
        }

        // 8. Center AFK Crystal Podium (at cx, cy+2, cz) + Floating Amethyst Crystal above
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 4.2) {
                    ops.add(new BlockOp(cx + dx, cy + 1, cz + dz,
                            d > 3.2 ? Material.GOLD_BLOCK : Material.SMOOTH_QUARTZ));
                }
            }
        }
        ops.add(new BlockOp(cx, cy + 1, cz, Material.SEA_LANTERN));

        // Floating crystal chandelier at cy + 12
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= 3) {
                        Material cMat = (dx == 0 && dy == 0 && dz == 0) ? Material.SEA_LANTERN : Material.AMETHYST_BLOCK;
                        ops.add(new BlockOp(cx + dx, cy + 12 + dy, cz + dz, cMat));
                    }
                }
            }
        }

        return ops;
    }

    private static class BlockOp {
        final int x, y, z;
        final Material material;

        BlockOp(int x, int y, int z, Material material) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.material = material;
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
