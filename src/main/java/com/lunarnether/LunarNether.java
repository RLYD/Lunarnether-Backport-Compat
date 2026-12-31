package com.lunarnether;

import com.lunarnether.gen.LunarWorldGenerator;
import com.lunarnether.gen.LunarStructureGenerator;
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

@Mod(modid = LunarNether.MODID, name = LunarNether.NAME, version = LunarNether.VERSION)
public class LunarNether {

    public static final String MODID = "lunarnether";
    public static final String NAME = "Lunar Nether";
    public static final String VERSION = "1.0";

    public static Logger logger;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        logger.info(NAME + " preInit.");

        Mixins.addConfiguration("mixins.lunarnether.json");
        logger.info("Lunar Nether Load Mixins.");

        // NOTE: The vanilla nether registration (-1 -> DimensionType.NETHER, WorldProviderHell)
        // is intentionally left untouched. Replacing it broke every mod that checks
        // DimensionType.NETHER. Client-only sky/brightness hooks live in WorldProviderMixin.
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        // Mob spawn limiter'ı kaydet
        MinecraftForge.EVENT_BUS.register(new NetherSpawnLimiter());

        // Generic fallback for dimensions that do not use ChunkGeneratorHell (or
        // where the fast-path mixin did not run). Idempotent: skips chunks that
        // already contain lunar terrain.
        GameRegistry.registerWorldGenerator(new LunarWorldGenerator(), 0);
        // 1.12.2 backport of the original abandoned_observatory structure.
        // Registered after the terrain pass so the lunar surface exists first.
        GameRegistry.registerWorldGenerator(new LunarStructureGenerator(), 1);

        // Client tarafı işlemleri
        if (event.getSide() == Side.CLIENT) {
            registerClientHandlers();
        }
        GameRegistry.addSmelting(
                new ItemStack(ModBlocks.lunarStone, 1),      // Girdi: lunarStone
                new ItemStack(ModBlocks.smoothLunarStone, 1),  // Çıktı: smoothLunarStone
                0.7F                                         // XP miktarı
        );

        logger.info(NAME + " init aşamasında yükleniyor.");
    }

    @SideOnly(Side.CLIENT)
    private void registerClientHandlers() {
        // Sky, brightness and celestial angle are handled by WorldProviderMixin.
        logger.info("Lunar Nether client hooks aktif.");
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        logger.info(NAME + " postInit aşamasında.");
        logger.info(NAME + " " + VERSION + " başarıyla yüklendi!");

    }
}
