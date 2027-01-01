package com.lunarnether.gen;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;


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

