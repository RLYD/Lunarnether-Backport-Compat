package com.lunarnether.gen;

import net.minecraft.block.state.IBlockState;


public interface BlockAccessor {
    IBlockState get(int x, int y, int z);

    void set(int x, int y, int z, IBlockState state);


    int maxY();


    long worldSeed();


    long noiseSeed();
}

