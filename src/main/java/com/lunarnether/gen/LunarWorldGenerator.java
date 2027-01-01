package com.lunarnether.gen;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;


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

