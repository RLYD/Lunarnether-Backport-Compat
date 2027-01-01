package com.lunarnether.compat;

import com.lunarnether.LunarConfig;
import com.lunarnether.LunarNether;
import com.lunarnether.items.ModItems;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.fml.common.Loader;


public final class FutureMcSmelting {
    private static final String BLAST_RECIPES = "thedarkcolour.futuremc.recipe.furnace.BlastFurnaceRecipes";
    private static final String BLAST_BLOCK = "futuremc:blast_furnace";

    private FutureMcSmelting() {
    }

    public static void register() {
        if (!Loader.isModLoaded("futuremc") || !LunarConfig.enableTitaniumSmelting
                || !LunarConfig.enableFutureMcBlastTitanium) {
            return;
        }
        boolean ingot = LunarConfig.listsContain(LunarConfig.titaniumIngotFurnaces, BLAST_BLOCK);
        boolean nugget = LunarConfig.listsContain(LunarConfig.titaniumNuggetFurnaces, BLAST_BLOCK);
        if (!ingot && !nugget) {
            return;
        }
        net.minecraft.item.Item output = ingot ? ModItems.TITANIUM_INGOT : ModItems.TITANIUM_NUGGET;
        try {
            Class<?> recipeClass = Class.forName(BLAST_RECIPES);
            Object instance = recipeClass.getField("INSTANCE").get(null);
            java.lang.reflect.Method addRecipe = recipeClass.getMethod("addRecipe", Ingredient.class, ItemStack.class);
            addRecipe.invoke(instance, Ingredient.fromStacks(new ItemStack(ModItems.RAW_ILMENITE)), new ItemStack(output));
            addRecipe.invoke(instance, Ingredient.fromStacks(new ItemStack(com.lunarnether.blocks.ModBlocks.berylliumOre)), new ItemStack(output));
            LunarNether.logger.info("Future MC blast furnace recipe: raw ilmenite / ilmenite ore -> " + output.getRegistryName());
        } catch (Throwable t) {
            LunarNether.logger.warn("Failed to register Future MC blast furnace recipes: " + t);
        }
    }
}

