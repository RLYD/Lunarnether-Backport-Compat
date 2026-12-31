package com.lunarnether.gen;

import com.lunarnether.blocks.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.gen.NoiseGeneratorPerlin;

import java.util.Random;

/**
 * Generator-agnostic lunar terrain pass.
 *
 * <p>The pass only reads and writes through a {@link BlockAccessor}, so the
 * exact same code drives the fast path (ChunkGeneratorHell.prepareHeights /
 * buildSurfaces via mixin) and the generic fallback path (IWorldGenerator on
 * an already generated chunk). It never overwrites blocks that belong to other
 * mods: natural terrain is only written into air, and only vanilla bedrock is
 * converted into astral rock.</p>
 */
public final class LunarTerrainGenerator {
    private LunarTerrainGenerator() {
    }

    // ---- vertical layout (relative to the detected bedrock ceiling) ----
    /** Vanilla nether bedrock ceiling top; also the fallback when no ceiling is found. */
    public static final int DEFAULT_CEILING_Y = 127;
    /** Raised above the ceiling before the height noise is applied (127 + 13 = 140). */
    private static final int FLAT_RAISE = 13;
    /** Maximum additional height noise can add on top of the flat level. */
    private static final int MAX_RAISE = 48;
    /** How deep the noise is allowed to carve below the flat level. */
    private static final int MAX_DEPRESSION = 3;
    /** Number of bedrock layers at the top of the ceiling that are converted. */
    private static final int CEILING_THICKNESS = 5;

    // ---- noise / decoration ----
    private static final long NOISE_SALT = 83749837L;
    private static final double PERLIN_SCALE = 0.25D;
    private static final double PERLIN_AMPLITUDE = 0.25D;
    private static final double CRATER_CHANCE = 0.007D;
    private static final int MIN_CRATER_RADIUS = 3;
    private static final int MAX_CRATER_RADIUS = 12;
    private static final int MAX_CRATER_RADIUS_CLAMP = 8;
    private static final double BERYLLIUM_CHANCE = 0.3D;
    private static final double BERYLLIUM_VEIN_CHANCE = 0.05D;

    /**
     * Finds the lunar base height for this chunk. Uses the actual bedrock
     * ceiling when one exists (the classic 123..127 range is normalised back to
     * 127 so the vanilla look is unchanged), otherwise falls back to the
     * classic value. Other mods are free to move or remove the ceiling.
     */
    public static int detectCeilingY(BlockAccessor a) {
        int top = Math.min(a.maxY(), DEFAULT_CEILING_Y + 96);
        int bottom = Math.max(1, DEFAULT_CEILING_Y - 64);
        int found = -1;
        // Sample a 4x4 grid of columns; the ceiling is essentially solid, so this
        // is representative and far cheaper than scanning every column.
        for (int sx = 0; sx < 16; sx += 4) {
            for (int sz = 0; sz < 16; sz += 4) {
                for (int y = top; y >= bottom; y--) {
                    if (a.get(sx, y, sz).getBlock() == Blocks.BEDROCK) {
                        if (y > found) {
                            found = y;
                        }
                        break;
                    }
                }
            }
        }
        if (found == -1) {
            return DEFAULT_CEILING_Y;
        }
        // Normalise small variations of the vanilla ceiling (holes in y=127 etc).
        if (found >= DEFAULT_CEILING_Y - (CEILING_THICKNESS - 1) && found <= DEFAULT_CEILING_Y) {
            return DEFAULT_CEILING_Y;
        }
        return found;
    }

    /** True if the chunk already carries lunar terrain (fast path or a previous fallback run). */
    public static boolean containsLunarTerrain(BlockAccessor a) {
        int top = Math.min(a.maxY(), DEFAULT_CEILING_Y + MAX_RAISE + FLAT_RAISE + 16);
        int bottom = Math.max(1, DEFAULT_CEILING_Y - 8);
        for (int sx = 0; sx < 16; sx += 4) {
            for (int sz = 0; sz < 16; sz += 4) {
                for (int y = bottom; y <= top; y++) {
                    if (isLunarBlock(a.get(sx, y, sz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Runs the terrain pass and returns the ceiling height that was used. */
    public static int generateTerrain(BlockAccessor a, int chunkX, int chunkZ) {
        final IBlockState air = Blocks.AIR.getDefaultState();
        final IBlockState lunarDust = ModBlocks.lunarDust.getDefaultState();
        final IBlockState lunarStone = ModBlocks.lunarStone.getDefaultState();
        final IBlockState berylliumOre = ModBlocks.berylliumOre.getDefaultState();

        final int ceilingY = detectCeilingY(a);
        final int flatY = ceilingY + FLAT_RAISE;
        final int topLimit = Math.min(a.maxY(), flatY + MAX_RAISE);

        // Background: fill air between the ceiling and the flat baseline with lunar stone.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = ceilingY; y <= flatY; y++) {
                    if (a.get(x, y, z).getBlock() == Blocks.AIR) {
                        a.set(x, y, z, lunarStone);
                    }
                }
            }
        }

        // Continuous height noise: same seed for every chunk keeps chunk borders seamless.
        final int border = 4;
        final int gridSize = 16 + 2 * border;
        double[][] noiseGrid = new double[gridSize][gridSize];
        NoiseGeneratorPerlin perlin = new NoiseGeneratorPerlin(new Random(a.noiseSeed() ^ NOISE_SALT), 6);
        final int baseX = chunkX * 16;
        final int baseZ = chunkZ * 16;
        for (int i = 0; i < gridSize; i++) {
            for (int j = 0; j < gridSize; j++) {
                int worldX = baseX + i - border;
                int worldZ = baseZ + j - border;
                double noiseValue1 = perlin.getValue(worldX * PERLIN_SCALE, worldZ * PERLIN_SCALE);
                double noiseValue2 = perlin.getValue(worldX * PERLIN_SCALE * 2, worldZ * PERLIN_SCALE * 2) * 0.5D;
                noiseGrid[i][j] = (noiseValue1 + noiseValue2) * PERLIN_AMPLITUDE;
            }
        }

        // Smoothing passes.
        for (int pass = 0; pass < 3; pass++) {
            double[][] smoothedGrid = new double[gridSize][gridSize];
            for (int i = 0; i < gridSize; i++) {
                for (int j = 0; j < gridSize; j++) {
                    double sum = 0;
                    double weightSum = 0;
                    for (int dx = -3; dx <= 3; dx++) {
                        for (int dz = -3; dz <= 3; dz++) {
                            int ni = i + dx;
                            int nj = j + dz;
                            if (ni >= 0 && ni < gridSize && nj >= 0 && nj < gridSize) {
                                double dist = Math.sqrt(dx * dx + dz * dz);
                                double weight = 1.0D / (dist + 1.0D);
                                sum += noiseGrid[ni][nj] * weight;
                                weightSum += weight;
                            }
                        }
                    }
                    smoothedGrid[i][j] = sum / weightSum;
                }
            }
            noiseGrid = smoothedGrid;
        }

        double[][] heightMap = new double[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                heightMap[x][z] = noiseGrid[x + border][z + border];
            }
        }

        // Height field.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                double noiseValue = heightMap[x][z];
                double modifier = Math.tanh(noiseValue * 0.4D) * 0.7D + 0.3D;
                int additionalHeight = (int) Math.round(noiseValue * modifier);
                if (additionalHeight < 0) {
                    additionalHeight = Math.max(-MAX_DEPRESSION, additionalHeight);
                }
                int finalHeight = flatY + additionalHeight;
                finalHeight = Math.min(finalHeight, topLimit);
                finalHeight = Math.max(finalHeight, flatY - MAX_DEPRESSION);

                if (finalHeight > flatY) {
                    for (int y = flatY + 1; y <= finalHeight; y++) {
                        if (a.get(x, y, z).getBlock() == Blocks.AIR) {
                            a.set(x, y, z, y == finalHeight ? lunarDust : lunarStone);
                        }
                    }
                } else if (finalHeight < flatY) {
                    // Carve only our own lunar material; never dig out other mods' blocks.
                    for (int y = finalHeight + 1; y <= flatY; y++) {
                        if (isLunarBlock(a.get(x, y, z))) {
                            a.set(x, y, z, air);
                        }
                    }
                }

                if (finalHeight == flatY) {
                    IBlockState atBaseline = a.get(x, finalHeight, z);
                    if (atBaseline.getBlock() == Blocks.AIR || isLunarBlock(atBaseline)) {
                        a.set(x, finalHeight, z, lunarDust);
                    }
                }
            }
        }

        // Remove floating lunar blocks that have no lateral support.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = ceilingY + 1; y < topLimit; y++) {
                    IBlockState current = a.get(x, y, z);
                    if (isLunarBlock(current)) {
                        IBlockState below = a.get(x, y - 1, z);
                        if (below.getBlock() == Blocks.AIR) {
                            int supportCount = 0;
                            if (x > 0 && a.get(x - 1, y, z).getBlock() != Blocks.AIR) supportCount++;
                            if (x < 15 && a.get(x + 1, y, z).getBlock() != Blocks.AIR) supportCount++;
                            if (z > 0 && a.get(x, y, z - 1).getBlock() != Blocks.AIR) supportCount++;
                            if (z < 15 && a.get(x, y, z + 1).getBlock() != Blocks.AIR) supportCount++;
                            if (supportCount < 2) {
                                a.set(x, y, z, air);
                            }
                        }
                    }
                }
            }
        }

        // Fill small basins.
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 15; z++) {
                for (int y = flatY - MAX_DEPRESSION; y <= flatY; y++) {
                    if (a.get(x, y, z).getBlock() == Blocks.AIR) {
                        int solidNeighbors = 0;
                        if (a.get(x + 1, y, z).getBlock() != Blocks.AIR) solidNeighbors++;
                        if (a.get(x - 1, y, z).getBlock() != Blocks.AIR) solidNeighbors++;
                        if (a.get(x, y, z + 1).getBlock() != Blocks.AIR) solidNeighbors++;
                        if (a.get(x, y, z - 1).getBlock() != Blocks.AIR) solidNeighbors++;
                        if (solidNeighbors >= 3 && y < flatY) {
                            a.set(x, y, z, lunarStone);
                        }
                    }
                }
            }
        }

        // Exposed lunar stone becomes dust on top.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = ceilingY + 1; y < topLimit; y++) {
                    IBlockState current = a.get(x, y, z);
                    if (current.getBlock() == ModBlocks.lunarStone) {
                        if (a.get(x, y + 1, z).getBlock() == Blocks.AIR) {
                            a.set(x, y, z, lunarDust);
                        }
                    }
                }
            }
        }

        // Per-chunk, thread-safe random derived from world seed and chunk coordinates.
        Random random = new Random(chunkSeed(a.worldSeed(), chunkX, chunkZ));

        generateBerylliumVeins(a, random, berylliumOre, lunarStone, ceilingY, flatY, topLimit);
        generateCraters(a, chunkX, chunkZ, random, berylliumOre, lunarDust, lunarStone, ceilingY, flatY, topLimit, air);

        // 1.20.1 features: ilmenite boulder (geode), small moon/tuff/ore rocks, tuff and
        // obsidian ore veins, and moon caves. They only touch lunar blocks or air.
        generateBoulders(a, random, ceilingY, topLimit, lunarStone, lunarDust, berylliumOre);
        generateExtraOres(a, random, ceilingY, flatY, lunarStone);
        generateSmallRocks(a, random, ceilingY, topLimit, lunarStone, lunarDust, berylliumOre);
        generateMoonCaves(a, random, ceilingY, topLimit, lunarStone, lunarDust, berylliumOre);

        return ceilingY;
    }

    // ---------------------------------------------------------------------
    // Features ported from the original 1.20.1 worldgen
    // ---------------------------------------------------------------------

    /**
     * Original "boulder": a geode of raw ilmenite / lunar stone / ilmenite ore.
     * Config: rarity 1/16, radius ~4, crack chance 0.5, filling raw_ilmenite_block.
     */
    private static void generateBoulders(BlockAccessor a, Random random, int ceilingY, int topLimit,
                                         IBlockState lunarStone, IBlockState lunarDust, IBlockState ore) {
        if (random.nextInt(16) != 0) {
            return;
        }
        int cx = 2 + random.nextInt(12);
        int cz = 2 + random.nextInt(12);
        int top = findSurfaceHeight(a, cx, cz, ceilingY, topLimit);
        int cy = Math.max(ceilingY + 3, top - 4 - random.nextInt(3));
        int radius = 4 + random.nextInt(2);
        boolean crack = random.nextDouble() < 0.5D;
        IBlockState filling = ModBlocks.rawIlmeniteBlock.getDefaultState();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int x = cx + dx, y = cy + dy, z = cz + dz;
                    if (x < 0 || x > 15 || z < 0 || z > 15 || y <= ceilingY || y > topLimit) {
                        continue;
                    }
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    // noisy shell using the per-chunk RNG for a geode-like outline
                    double shell = radius - 0.35D - random.nextDouble() * 0.7D;
                    if (dist > radius) {
                        continue;
                    }
                    IBlockState cur = a.get(x, y, z);
                    if (!isLunarBlock(cur) && cur.getBlock() != Blocks.AIR) {
                        continue;
                    }
                    IBlockState target = null;
                    if (dist <= shell - 1.6D) {
                        target = filling;
                    } else if (dist <= shell - 0.8D) {
                        target = random.nextDouble() < 0.25D ? ore : lunarStone;
                    } else if (dist <= shell) {
                        target = lunarStone;
                    } else if (dist <= radius) {
                        if (random.nextDouble() < 0.15D) {
                            target = ore;
                        } else if (random.nextDouble() < 0.1D) {
                            target = lunarDust;
                        }
                    }
                    if (crack && Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && Math.abs(dz) <= 1 && random.nextDouble() < 0.15D) {
                        target = Blocks.AIR.getDefaultState();
                    }
                    if (target != null) {
                        a.set(x, y, z, target);
                    }
                }
            }
        }
    }

    /**
     * Original ore_nether_tuff (height 128..132, rare) and ore_nether_obsidian
     * (height 120..124 in 1.20; mapped into the lunar layer here so it is not
     * buried under the 1.12.2 bedrock ceiling).
     */
    private static void generateExtraOres(BlockAccessor a, Random random, int ceilingY, int flatY, IBlockState lunarStone) {
        IBlockState tuff = ModBlocks.tuff.getDefaultState();
        IBlockState obsidian = Blocks.OBSIDIAN.getDefaultState();
        if (random.nextInt(2) == 0) {
            int veins = 8;
            for (int i = 0; i < veins; i++) {
                int ox = 1 + random.nextInt(14), oy = ceilingY + random.nextInt(5), oz = 1 + random.nextInt(14);
                replaceVein(a, random, ox, oy, oz, 16 + random.nextInt(9), tuff,
                        new Block[]{ModBlocks.lunarStone, Blocks.NETHERRACK, Blocks.AIR},
                        new Block[]{ModBlocks.astralrock, Blocks.BEDROCK});
            }
        }
        if (random.nextInt(2) == 0) {
            for (int i = 0; i < 8; i++) {
                int ox = 1 + random.nextInt(14), oy = ceilingY + 1 + random.nextInt(Math.max(1, flatY - ceilingY)), oz = 1 + random.nextInt(14);
                replaceVein(a, random, ox, oy, oz, 16 + random.nextInt(9), obsidian,
                        new Block[]{ModBlocks.lunarStone, Blocks.NETHERRACK, Blocks.AIR},
                        new Block[]{ModBlocks.astralrock, Blocks.BEDROCK});
            }
        }
    }

    /** Small random blob replacement (approximation of the original ore feature). */
    private static void replaceVein(BlockAccessor a, Random random, int sx, int sy, int sz, int size,
                                    IBlockState target, Block[] replaceable, Block[] never) {
        double x = sx, y = sy, z = sz;
        for (int i = 0; i < size; i++) {
            int bx = (int) Math.round(x), by = (int) Math.round(y), bz = (int) Math.round(z);
            if (bx >= 0 && bx < 16 && bz >= 0 && bz < 16 && by > 0 && by <= a.maxY()) {
                Block cur = a.get(bx, by, bz).getBlock();
                boolean ok = false;
                for (Block b : replaceable) {
                    if (b == cur) {
                        ok = true;
                        break;
                    }
                }
                boolean banned = false;
                for (Block b : never) {
                    if (b == cur) {
                        banned = true;
                        break;
                    }
                }
                if (ok && !banned) {
                    a.set(bx, by, bz, target);
                }
            }
            x += (random.nextDouble() - 0.5D) * 1.6D;
            y += (random.nextDouble() - 0.5D) * 1.2D;
            z += (random.nextDouble() - 0.5D) * 1.6D;
        }
    }

    /**
     * Original small_moonstone_rock (1/8), small_ore_rock (1/24) and
     * small_tuff_rock (1/12): small boulder clusters on the lunar surface.
     */
    private static void generateSmallRocks(BlockAccessor a, Random random, int ceilingY, int topLimit,
                                           IBlockState lunarStone, IBlockState lunarDust, IBlockState ore) {
        if (random.nextInt(8) == 0) {
            placeRockCluster(a, random, ceilingY, topLimit, lunarStone);
        }
        if (random.nextInt(24) == 0) {
            placeRockCluster(a, random, ceilingY, topLimit, ore);
        }
        if (random.nextInt(12) == 0) {
            placeRockCluster(a, random, ceilingY, topLimit, ModBlocks.tuff.getDefaultState());
        }
    }

    private static void placeRockCluster(BlockAccessor a, Random random, int ceilingY, int topLimit, IBlockState state) {
        int cx = 1 + random.nextInt(14);
        int cz = 1 + random.nextInt(14);
        int cy = findSurfaceHeight(a, cx, cz, ceilingY, topLimit);
        int cycles = 3;
        for (int c = 0; c < cycles; c++) {
            int xo = random.nextInt(2), yo = random.nextInt(2), zo = random.nextInt(2);
            float radius = (xo + yo + zo) * 0.333F + 0.5F;
            for (int x = cx - xo; x <= cx + xo; x++) {
                for (int y = cy - yo; y <= cy + yo; y++) {
                    for (int z = cz - zo; z <= cz + zo; z++) {
                        if (x < 0 || x > 15 || z < 0 || z > 15 || y <= ceilingY || y > topLimit) {
                            continue;
                        }
                        double dx = x - cx, dy = y - cy, dz = z - cz;
                        if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                            Block cur = a.get(x, y, z).getBlock();
                            if (cur == Blocks.AIR || isLunarBlock(a.get(x, y, z))) {
                                a.set(x, y, z, state);
                            }
                        }
                    }
                }
            }
            cx += -1 + random.nextInt(2);
            cy -= random.nextInt(2);
            cz += -1 + random.nextInt(2);
            cy = Math.max(ceilingY + 1, Math.min(topLimit, cy));
        }
    }

    /** Original moon_cave carver: sparse caves in the lunar layer, never touching other mods' blocks. */
    private static void generateMoonCaves(BlockAccessor a, Random random, int ceilingY, int topLimit,
                                          IBlockState lunarStone, IBlockState lunarDust, IBlockState ore) {
        if (random.nextInt(20) != 0) {
            return;
        }
        int caves = 1 + random.nextInt(2);
        for (int i = 0; i < caves; i++) {
            double x = 2 + random.nextInt(12);
            double z = 2 + random.nextInt(12);
            double y = ceilingY + 4 + random.nextInt(Math.max(1, topLimit - ceilingY - 8));
            double dirX = (random.nextDouble() - 0.5D) * 0.6D;
            double dirY = (random.nextDouble() - 0.5D) * 0.4D;
            double dirZ = (random.nextDouble() - 0.5D) * 0.6D;
            int length = 12 + random.nextInt(18);
            double radius = 1.2D + random.nextDouble() * 1.3D;
            for (int step = 0; step < length; step++) {
                int cr = (int) Math.ceil(radius);
                for (int dx = -cr; dx <= cr; dx++) {
                    for (int dy = -cr; dy <= cr; dy++) {
                        for (int dz = -cr; dz <= cr; dz++) {
                            double d = dx * dx + dy * dy + dz * dz;
                            if (d > radius * radius) {
                                continue;
                            }
                            int bx = (int) Math.round(x) + dx;
                            int by = (int) Math.round(y) + dy;
                            int bz = (int) Math.round(z) + dz;
                            if (bx < 0 || bx > 15 || bz < 0 || bz > 15 || by <= ceilingY || by > topLimit) {
                                continue;
                            }
                            Block cur = a.get(bx, by, bz).getBlock();
                            if (cur == ModBlocks.lunarStone || cur == ModBlocks.lunarDust || cur == ModBlocks.berylliumOre) {
                                a.set(bx, by, bz, Blocks.AIR.getDefaultState());
                            }
                        }
                    }
                }
                x += dirX + (random.nextDouble() - 0.5D) * 0.4D;
                y += dirY + (random.nextDouble() - 0.5D) * 0.3D;
                z += dirZ + (random.nextDouble() - 0.5D) * 0.4D;
                if (x < 1 || x > 14 || z < 1 || z > 14 || y < ceilingY + 2 || y > topLimit - 1) {
                    break;
                }
                radius += (random.nextDouble() - 0.5D) * 0.25D;
                radius = Math.max(0.8D, Math.min(3.0D, radius));
            }
        }
    }

    /**
     * Converts the detected bedrock ceiling into astral rock. Only vanilla
     * bedrock is touched, so other mods' structures and blocks are preserved.
     */
    public static void replaceCeiling(BlockAccessor a) {
        int ceilingY = detectCeilingY(a);
        IBlockState astralRock = ModBlocks.astralrock.getDefaultState();
        int bottom = ceilingY - (CEILING_THICKNESS - 1);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = ceilingY; y >= bottom; y--) {
                    if (y >= 0 && y <= a.maxY() && a.get(x, y, z).getBlock() == Blocks.BEDROCK) {
                        a.set(x, y, z, astralRock);
                    }
                }
            }
        }
    }

    /**
     * Full pass on a world chunk (fallback path). Skips chunks that already
     * have lunar terrain from the fast path or a previous run.
     */
    public static boolean generateWorldChunk(BlockAccessor a, int chunkX, int chunkZ) {
        if (containsLunarTerrain(a)) {
            return false;
        }
        generateTerrain(a, chunkX, chunkZ);
        replaceCeiling(a);
        return true;
    }

    private static void generateCraters(BlockAccessor a, int chunkX, int chunkZ, Random random,
                                        IBlockState berylliumOre, IBlockState lunarDust, IBlockState lunarStone,
                                        int ceilingY, int flatY, int topLimit, IBlockState air) {
        int craterCenters = 2;
        for (int i = 0; i < craterCenters; i++) {
            int centerX = random.nextInt(16);
            int centerZ = random.nextInt(16);
            if (random.nextDouble() >= CRATER_CHANCE * 0.5D) {
                continue;
            }
            int radius = MIN_CRATER_RADIUS + random.nextInt(MAX_CRATER_RADIUS - MIN_CRATER_RADIUS);
            radius = Math.min(radius, MAX_CRATER_RADIUS_CLAMP);
            int depth = Math.max(2, radius / 3);
            depth = Math.min(depth, 5);

            int centerY = findSurfaceHeight(a, centerX, centerZ, ceilingY, topLimit);
            if (centerY < flatY) {
                centerY = flatY;
            }
            if (centerY > topLimit) {
                centerY = topLimit;
            }

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance > radius) {
                        continue;
                    }
                    int worldX = centerX + dx;
                    int worldZ = centerZ + dz;
                    if (worldX < 0 || worldX >= 16 || worldZ < 0 || worldZ >= 16) {
                        continue;
                    }

                    double depthFactor = 1.0D - (distance / radius);
                    int craterDepth = (int) Math.round(depth * depthFactor * depthFactor);

                    for (int y = 0; y <= craterDepth; y++) {
                        int targetY = centerY - y;
                        if (targetY >= ceilingY && targetY <= topLimit && isLunarBlock(a.get(worldX, targetY, worldZ))) {
                            a.set(worldX, targetY, worldZ, air);
                        }
                    }

                    // Crater rim: only fills air, never overwrites existing blocks.
                    if (distance > radius * 0.8D) {
                        double rimHeight = (radius - distance) / (radius * 0.2D);
                        rimHeight = Math.min(rimHeight, 1.5D);
                        int rimBlocks = Math.min((int) Math.ceil(rimHeight), 2);
                        for (int y = 1; y <= rimBlocks; y++) {
                            int targetY = centerY + y;
                            if (targetY >= ceilingY && targetY <= topLimit && a.get(worldX, targetY, worldZ).getBlock() == Blocks.AIR) {
                                a.set(worldX, targetY, worldZ, y == rimBlocks ? lunarDust : lunarStone);
                            }
                        }
                    }

                    int baseY = centerY - craterDepth;
                    if (baseY >= ceilingY && baseY <= topLimit) {
                        if (isLunarBlock(a.get(worldX, baseY, worldZ)) || a.get(worldX, baseY, worldZ).getBlock() == Blocks.AIR) {
                            a.set(worldX, baseY, worldZ, lunarDust);
                            if (random.nextDouble() < BERYLLIUM_CHANCE) {
                                if (random.nextDouble() < 0.5D) {
                                    a.set(worldX, baseY, worldZ, berylliumOre);
                                } else if (baseY - 1 >= ceilingY && isLunarBlock(a.get(worldX, baseY - 1, worldZ))) {
                                    a.set(worldX, baseY - 1, worldZ, berylliumOre);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static int findSurfaceHeight(BlockAccessor a, int x, int z, int ceilingY, int topLimit) {
        if (x < 0 || x >= 16 || z < 0 || z >= 16) {
            return ceilingY + FLAT_RAISE;
        }
        for (int y = topLimit; y >= ceilingY; y--) {
            if (a.get(x, y, z).getBlock() != Blocks.AIR) {
                return y;
            }
        }
        return ceilingY + FLAT_RAISE;
    }

    private static void generateBerylliumVeins(BlockAccessor a, Random random, IBlockState berylliumOre,
                                               IBlockState lunarStone, int ceilingY, int flatY, int topLimit) {
        int veinsPerChunk = 5 + random.nextInt(10);
        for (int vein = 0; vein < veinsPerChunk; vein++) {
            if (random.nextDouble() >= BERYLLIUM_VEIN_CHANCE) {
                continue;
            }
            int startX = random.nextInt(16);
            int startZ = random.nextInt(16);
            int startY = ceilingY + random.nextInt(flatY - ceilingY);

            int veinSize = 10 + random.nextInt(20);
            double dirX = random.nextDouble() - 0.5D;
            double dirZ = random.nextDouble() - 0.5D;
            double dirY = (random.nextDouble() - 0.5D) * 0.5D;
            double length = Math.sqrt(dirX * dirX + dirZ * dirZ + dirY * dirY);
            dirX /= length;
            dirZ /= length;
            dirY /= length;

            double x = startX;
            double y = startY;
            double z = startZ;
            for (int i = 0; i < veinSize; i++) {
                int blockX = (int) Math.round(x);
                int blockY = (int) Math.round(y);
                int blockZ = (int) Math.round(z);
                if (blockX >= 0 && blockX < 16 && blockZ >= 0 && blockZ < 16
                        && blockY >= ceilingY && blockY <= topLimit) {
                    if (a.get(blockX, blockY, blockZ).getBlock() == ModBlocks.lunarStone) {
                        a.set(blockX, blockY, blockZ, berylliumOre);
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                for (int dz = -1; dz <= 1; dz++) {
                                    if ((dx == 0 && dy == 0 && dz == 0)
                                            || Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) {
                                        continue;
                                    }
                                    int nx = blockX + dx;
                                    int ny = blockY + dy;
                                    int nz = blockZ + dz;
                                    if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16
                                            && ny >= ceilingY && ny <= topLimit
                                            && random.nextDouble() < 0.2D
                                            && a.get(nx, ny, nz).getBlock() == ModBlocks.lunarStone) {
                                        a.set(nx, ny, nz, berylliumOre);
                                    }
                                }
                            }
                        }
                    }
                }
                x += dirX + (random.nextDouble() - 0.5D) * 0.3D;
                y += dirY + (random.nextDouble() - 0.5D) * 0.3D;
                z += dirZ + (random.nextDouble() - 0.5D) * 0.3D;
            }
        }
    }

    public static boolean isLunarBlock(IBlockState state) {
        Block block = state.getBlock();
        return block == ModBlocks.lunarStone || block == ModBlocks.lunarDust
                || block == ModBlocks.berylliumOre || block == ModBlocks.astralrock;
    }

    /**
     * True when the chunk already carries a lunar surface above the ceiling.
     * Used by the structure generator so structures only place on generated moon terrain.
     */
    public static boolean hasLunarSurface(net.minecraft.world.chunk.Chunk chunk, int chunkX, int chunkZ,
                                          net.minecraft.world.World world) {
        if (chunk == null) {
            return false;
        }
        // Sample the chunk's local storage directly; never touch the World block API
        // from inside chunk population.
        for (int x = 0; x < 16; x += 3) {
            for (int z = 0; z < 16; z += 3) {
                for (int y = DEFAULT_CEILING_Y + FLAT_RAISE; y <= Math.min(255, DEFAULT_CEILING_Y + FLAT_RAISE + MAX_RAISE); y++) {
                    if (isLunarBlock(chunk.getBlockState(x, y, z))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static long chunkSeed(long worldSeed, int chunkX, int chunkZ) {
        long seed = worldSeed ^ NOISE_SALT;
        seed ^= chunkX * 341873128712L;
        seed ^= chunkZ * 132897987541L;
        return seed;
    }
}
