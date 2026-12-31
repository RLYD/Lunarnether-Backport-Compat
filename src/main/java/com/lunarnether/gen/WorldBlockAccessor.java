package com.lunarnether.gen;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * Block view over a generated world chunk. Used as the generic fallback for
 * dimensions whose chunk generator is not ChunkGeneratorHell (or did not run
 * our fast-path injection).
 *
 * <p>The fallback runs while the chunk is still being populated. Writing through
 * {@link World#setBlockState} there notifies neighbours, which can load and
 * populate another chunk (and even re-enter this chunk's populate) - with
 * generators such as Nether API's that ends in a StackOverflowError. Therefore
 * this accessor only touches the target {@link Chunk}'s own storage.</p>
 */
public final class WorldBlockAccessor implements BlockAccessor {
    private final World world;
    private final Chunk chunk;
    private final int baseX;
    private final int baseZ;
    private final int maxY;

    public WorldBlockAccessor(World world, Chunk chunk, int chunkX, int chunkZ) {
        this.world = world;
        this.chunk = chunk;
        this.baseX = chunkX << 4;
        this.baseZ = chunkZ << 4;
        // Do NOT use world.getActualHeight() here: in 1.12.2 the nether provider
        // (and Nether API's WorldProviderNether with tallNether=false) report 128,
        // which would clamp the height field to 127 and flatten the moon surface.
        // A 1.12.2 chunk always stores 256 blocks; the lunar layer starts at the
        // detected ceiling (127 by default) and rises above it.
        this.maxY = 255;
    }

    @Override
    public IBlockState get(int x, int y, int z) {
        return chunk.getBlockState(x, y, z);
    }

    @Override
    public void set(int x, int y, int z, IBlockState state) {
        IBlockState old = chunk.getBlockState(x, y, z);
        if (old == state) {
            return;
        }
        // Chunk-level write: updates the chunk's storage, height map and local
        // lighting without notifying neighbours or touching other chunks.
        chunk.setBlockState(new BlockPos(baseX + x, y, baseZ + z), state);
        chunk.markDirty();
    }

    @Override
    public int maxY() {
        return maxY;
    }

    @Override
    public long worldSeed() {
        return world.getSeed();
    }

    @Override
    public long noiseSeed() {
        return world.getSeed();
    }
}
