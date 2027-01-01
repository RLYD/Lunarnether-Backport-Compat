package com.lunarnether.gen;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;



public final class LunarHeight {
    private static final int SAMPLE_STEP = 4;

    private LunarHeight() {
    }


    public static int defaultStart() {
        return LunarTerrainGenerator.DEFAULT_CEILING_Y + 1;
    }


    public static int fallbackStart(World world) {
        if (world == null) {
            return defaultStart();
        }
        int actual = world.getActualHeight();

        if (actual > 128) {
            return actual - 1;
        }
        return defaultStart();
    }


    public static boolean isLunarY(World world, int y) {
        if (world == null || world.provider == null || world.provider.getDimension() != -1) {
            return false;
        }
        return y >= startY(world);
    }


    public static int startY(World world) {
        if (world == null) {
            return defaultStart();
        }
        int fallback = fallbackStart(world);
        if (world.playerEntities == null || world.playerEntities.isEmpty()) {
            return fallback;
        }
        net.minecraft.entity.player.EntityPlayer p = world.playerEntities.get(0);
        return startY(world, (int) Math.floor(p.posX) >> 4, (int) Math.floor(p.posZ) >> 4, fallback);
    }

    public static int startY(World world, int chunkX, int chunkZ, int fallback) {
        if (world == null || world.getChunkProvider() == null) {
            return fallback;
        }
        Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
        if (chunk == null) {
            return fallback;
        }
        int ceiling = -1;
        for (int sx = 0; sx < 16; sx += SAMPLE_STEP) {
            for (int sz = 0; sz < 16; sz += SAMPLE_STEP) {
                for (int y = world.getActualHeight() - 1; y >= 63; y--) {
                    IBlockState state = chunk.getBlockState(sx, y, sz);
                    if (state.getBlock() == net.minecraft.init.Blocks.BEDROCK) {
                        if (y > ceiling) {
                            ceiling = y;
                        }
                        break;
                    }
                }
            }
        }
        if (ceiling < 0) {
            return fallback;
        }
        return ceiling + 1;
    }


    public static boolean isLunarPos(World world, double x, double y, double z) {
        if (world == null || world.provider == null || world.provider.getDimension() != -1) {
            return false;
        }
        int start = world.getChunkProvider() != null
                ? startY(world, (int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4, fallbackStart(world))
                : fallbackStart(world);
        return y >= start;
    }
}
