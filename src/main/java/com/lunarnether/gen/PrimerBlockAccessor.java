package com.lunarnether.gen;

import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.ChunkPrimer;


public final class PrimerBlockAccessor implements BlockAccessor {
    private final ChunkPrimer primer;
    private final long worldSeed;

    public PrimerBlockAccessor(ChunkPrimer primer, long worldSeed) {
        this.primer = primer;
        this.worldSeed = worldSeed;
    }

    @Override
    public IBlockState get(int x, int y, int z) {
        return primer.getBlockState(x, y, z);
    }

    @Override
    public void set(int x, int y, int z, IBlockState state) {
        primer.setBlockState(x, y, z, state);
    }

    @Override
    public int maxY() {

        return 255;
    }

    @Override
    public long worldSeed() {
        return worldSeed;
    }

    @Override
    public long noiseSeed() {
        return worldSeed;
    }
}

