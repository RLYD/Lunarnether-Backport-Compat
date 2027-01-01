package com.lunarnether;

import com.lunarnether.gen.LunarWorldGenerator;
import com.lunarnether.gen.LunarStructureGenerator;
import com.lunarnether.compat.FutureMcSmelting;
import com.lunarnether.items.ModItems;
import com.lunarnether.mobspawn.NetherSpawnLimiter;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixins;
import com.lunarnether.blocks.ModBlocks;
import net.minecraft.item.ItemStack;

@Mod(modid = LunarNether.MODID, name = LunarNether.NAME, version = LunarNether.VERSION,
        dependencies = "required-after:nether_api")
public class LunarNether {

    public static final String MODID = "lunarnether";
    public static final String NAME = "Lunar Nether";
    public static final String VERSION = "1.1";

    public static Logger logger;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        logger.info(NAME + " preInit.");
        LunarConfig.load(event.getModConfigurationDirectory());

        Mixins.addConfiguration("mixins.lunarnether.json");
        logger.info("Lunar Nether Load Mixins.");


    }

    @EventHandler
    public void init(FMLInitializationEvent event) {

        MinecraftForge.EVENT_BUS.register(new NetherSpawnLimiter());


        GameRegistry.registerWorldGenerator(new LunarWorldGenerator(), 0);


        GameRegistry.registerWorldGenerator(new LunarStructureGenerator(), 1);


        com.lunarnether.compat.NetherApiCompat.register();


        if (event.getSide() == Side.CLIENT) {
            registerClientHandlers();
        }
        GameRegistry.addSmelting(
                new ItemStack(ModBlocks.lunarStone, 1),
                new ItemStack(ModBlocks.smoothLunarStone, 1),
                0.7F
        );


        GameRegistry.addSmelting(new ItemStack(ModItems.RAW_ILMENITE), new ItemStack(net.minecraft.init.Items.IRON_INGOT), 1.0F);
        GameRegistry.addSmelting(new ItemStack(ModBlocks.berylliumOre), new ItemStack(net.minecraft.init.Items.IRON_INGOT), 1.0F);
        GameRegistry.addSmelting(new ItemStack(ModBlocks.lunarDust), new ItemStack(net.minecraft.init.Blocks.GLASS), 0.1F);

        logger.info(NAME + " init aşamasında yükleniyor.");
    }

    @SideOnly(Side.CLIENT)
    private void registerClientHandlers() {

        logger.info("Lunar Nether client hooks aktif.");
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        logger.info(NAME + " postInit aşamasında.");
        FutureMcSmelting.register();
        logger.info(NAME + " " + VERSION + " başarıyla yüklendi!");

    }
}

