package com.lunarnether.blocks;

import com.lunarnether.items.ModItems;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;


import java.util.ArrayList;
import java.util.List;

public class BlockBerylliumOre extends BaseBlock {

    public BlockBerylliumOre(String name, Material material, float hardness, float resistance, String tool, int harvestLevel, SoundType sound) {
        super(name, material, hardness, resistance, tool, harvestLevel, sound);
    }


    @Override
    public List<ItemStack> getDrops(net.minecraft.world.IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        List<ItemStack> drops = new ArrayList<>();
        java.util.Random rand = world instanceof net.minecraft.world.World
                ? ((net.minecraft.world.World) world).rand : new java.util.Random();
        int count = 1 + rand.nextInt(3 + Math.max(0, fortune));
        drops.add(new ItemStack(ModItems.RAW_ILMENITE, count));
        return drops;
    }
}

