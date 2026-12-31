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

        return ceilingY;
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

    private static boolean isLunarBlock(IBlockState state) {
        Block block = state.getBlock();
        return block == ModBlocks.lunarStone || block == ModBlocks.lunarDust
                || block == ModBlocks.berylliumOre || block == ModBlocks.astralrock;
    }

    private static long chunkSeed(long worldSeed, int chunkX, int chunkZ) {
        long seed = worldSeed ^ NOISE_SALT;
        seed ^= chunkX * 341873128712L;
        seed ^= chunkZ * 132897987541L;
        return seed;
    }
}
