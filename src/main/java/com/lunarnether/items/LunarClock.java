package com.lunarnether.items;

import com.lunarnether.tabs.CreativeTabLunarNether;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;


public class LunarClock extends Item {
    public LunarClock() {
        this.setRegistryName("lunar_clock");
        this.setTranslationKey("lunar_clock");
        this.setCreativeTab(CreativeTabLunarNether.LUNAR_NETHER_TAB);
        this.setMaxStackSize(1);
        this.addPropertyOverride(new ResourceLocation("moon_phase"), new IItemPropertyGetterImpl());
    }

    private static final class IItemPropertyGetterImpl implements net.minecraft.item.IItemPropertyGetter {
        @Override
        public float apply(ItemStack stack, World world, EntityLivingBase entity) {
            if (world == null) {
                return 0.0F;
            }
            return world.getMoonPhase() / 8.0F;
        }
    }
}

