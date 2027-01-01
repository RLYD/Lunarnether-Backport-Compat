package com.lunarnether.items;

import net.minecraft.item.Item;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.ResourceLocation;

public class BerylliumIngot extends Item {

    public BerylliumIngot() {

        this.setRegistryName(new ResourceLocation("lunarnether", "beryllium_ingot"));
        this.setTranslationKey("beryllium_ingot");
        setCreativeTab(CreativeTabs.MATERIALS);
    }
}

