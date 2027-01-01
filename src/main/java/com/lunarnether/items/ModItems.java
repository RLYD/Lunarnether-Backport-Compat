package com.lunarnether.items;

import com.lunarnether.tabs.CreativeTabLunarNether;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber
public class ModItems {


    public static final Item BERYLLIUM_INGOT = new BerylliumIngot();

    public static final Item RAW_ILMENITE = new SimpleItem("raw_ilmenite");
    public static final Item TITANIUM_INGOT = new SimpleItem("titanium_ingot");
    public static final Item TITANIUM_NUGGET = new SimpleItem("titanium_nugget");
    public static final Item LUNAR_CLOCK = new LunarClock();

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(BERYLLIUM_INGOT, RAW_ILMENITE, TITANIUM_INGOT, TITANIUM_NUGGET, LUNAR_CLOCK);
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void registerModels(ModelRegistryEvent event) {
        registerModel(BERYLLIUM_INGOT);
        registerModel(RAW_ILMENITE);
        registerModel(TITANIUM_INGOT);
        registerModel(TITANIUM_NUGGET);
        registerModel(LUNAR_CLOCK);
    }

    @SideOnly(Side.CLIENT)
    private static void registerModel(Item item) {
        if (item.getRegistryName() != null) {
            ModelLoader.setCustomModelResourceLocation(
                    item,
                    0,
                    new ModelResourceLocation(item.getRegistryName(), "inventory")
            );
        } else {
            System.err.println("registerModel: Registry name is null for item: " + item);
        }
    }

    public static class SimpleItem extends Item {
        public SimpleItem(String name) {
            this.setRegistryName(name);
            this.setTranslationKey(name);
            this.setCreativeTab(CreativeTabLunarNether.LUNAR_NETHER_TAB);
        }
    }
}

