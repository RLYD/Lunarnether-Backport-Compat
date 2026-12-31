package com.lunarnether.gen;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/**
 * Generic fallback path for any chunk generator that is not ChunkGeneratorHell
 * (or where our fast-path injection did not run). Runs after the chunk has been
 * generated and populated by whatever generator the dimension uses, and only
 * fills air / converts vanilla bedrock, so existing mod terrain and structures
 * are preserved.
 *
 * <p>Chunks already carrying lunar terrain (the vanilla fast path) are skipped,
 * which makes this idempotent across chunk reloads.</p>
 *
 * <p>All writes go directly to the chunk being populated (see
 * {@link WorldBlockAccessor}); the world-level block API is deliberately not
 * used here because it would load/populate neighbouring chunks from inside
 * populate and can recurse infinitely.</p>
 */
public class LunarWorldGenerator implements IWorldGenerator {
    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator,
                         IChunkProvider chunkProvider) {
        if (world.isRemote || world.provider.getDimension() != -1) {
            return;
        }
        Chunk chunk = chunkProvider.getLoadedChunk(chunkX, chunkZ);
        if (chunk == null) {
            return;
        }
        BlockAccessor accessor = new WorldBlockAccessor(world, chunk, chunkX, chunkZ);
        LunarTerrainGenerator.generateWorldChunk(accessor, chunkX, chunkZ);
    }
}
