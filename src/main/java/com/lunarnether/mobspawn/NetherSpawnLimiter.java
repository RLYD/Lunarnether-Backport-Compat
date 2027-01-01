package com.lunarnether.mobspawn;

import com.lunarnether.gen.LunarHeight;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.Event.Result;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NetherSpawnLimiter {
    private static final Logger LOGGER = LogManager.getLogger();

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        Entity entity = event.getEntity();
        World world = entity.world;


        if (LunarHeight.isLunarPos(world, entity.posX, entity.posY, entity.posZ)) {

            event.setResult(Result.DENY);
            if (!world.isRemote && world.rand.nextInt(100) == 0) {
                LOGGER.debug("Lunar layer mob spawn blocked: " + entity.getName());
            }
        }
    }
}

