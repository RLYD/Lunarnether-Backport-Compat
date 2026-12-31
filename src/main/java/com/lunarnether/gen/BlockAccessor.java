package com.lunarnether.gen;

import net.minecraft.block.state.IBlockState;

/**
 * Chunk-local block view used by the lunar terrain pass. Coordinates are local
 * to the chunk (0..15), the same convention ChunkPrimer uses, so the exact same
 * terrain code can run both while a chunk is being primed and on an already
 * generated world chunk (fallback path for non-vanilla chunk generators).
 */
public interface BlockAccessor {
    IBlockState get(int x, int y, int z);

    void set(int x, int y, int z, IBlockState state);

    /** Highest usable y coordinate (inclusive). */
    int maxY();

    /** World seed, used to derive stable per-chunk random generators. */
    long worldSeed();

    /** Seed used for the continuous noise field (shared by all chunks of the world). */
    long noiseSeed();
}
