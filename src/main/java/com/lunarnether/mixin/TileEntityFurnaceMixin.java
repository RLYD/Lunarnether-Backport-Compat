package com.lunarnether.mixin;

import com.lunarnether.LunarConfig;
import com.lunarnether.items.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;


@Mixin(TileEntityFurnace.class)
public abstract class TileEntityFurnaceMixin {
    @Redirect(method = {"canSmelt", "smeltItem"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/item/crafting/FurnaceRecipes;getSmeltingResult(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;"))
    private ItemStack lunar$getSmeltingResult(FurnaceRecipes recipes, ItemStack input) {
        if (input != null && !input.isEmpty()) {
            boolean raw = input.getItem() == ModItems.RAW_ILMENITE;
            boolean ore = input.getItem() == net.minecraft.item.Item.getItemFromBlock(com.lunarnether.blocks.ModBlocks.berylliumOre);
            if (raw || ore) {
                TileEntityFurnace self = (TileEntityFurnace) (Object) this;
                String id = lunar$furnaceId(self);
                if (LunarConfig.enableTitaniumSmelting) {
                    if (LunarConfig.listsContain(LunarConfig.titaniumIngotFurnaces, id)) {
                        return new ItemStack(ModItems.TITANIUM_INGOT);
                    }
                    if (LunarConfig.listsContain(LunarConfig.titaniumNuggetFurnaces, id)) {
                        return new ItemStack(ModItems.TITANIUM_NUGGET);
                    }
                }
                return new ItemStack(net.minecraft.init.Items.IRON_INGOT);
            }
        }
        return recipes.getSmeltingResult(input);
    }

    private static String lunar$furnaceId(TileEntityFurnace furnace) {
        World world = furnace.getWorld();
        BlockPos pos = furnace.getPos();
        if (world == null || pos == null) {
            return null;
        }
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        ResourceLocation name = block.getRegistryName();
        return name == null ? null : name.toString();
    }
}

