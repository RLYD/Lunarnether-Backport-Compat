package com.lunarnether;

import net.minecraftforge.common.config.Configuration;

import java.io.File;


public final class LunarConfig {
    public static boolean enableTitaniumSmelting = true;
    public static boolean enableFutureMcBlastTitanium = true;
    public static String[] titaniumIngotFurnaces = new String[]{};
    public static String[] titaniumNuggetFurnaces = new String[]{"futuremc:blast_furnace"};

    private LunarConfig() {
    }

    public static void load(File configDir) {
        Configuration cfg = new Configuration(new File(configDir, "lunarnether.cfg"));
        try {
            cfg.load();
            enableTitaniumSmelting = cfg.getBoolean("enableTitaniumSmelting", "smelting", true,
                    "Master switch: allow furnaces listed below to smelt raw ilmenite / ilmenite ore into titanium. "
                            + "When false, everything smelts into iron ingots.");
            enableFutureMcBlastTitanium = cfg.getBoolean("enableFutureMcBlastTitanium", "smelting", true,
                    "When Future MC is installed, register titanium recipes in its blast furnace "
                            + "(output decided by the furnace lists below). Normal furnaces smelt iron.");
            titaniumIngotFurnaces = cfg.getStringList("titaniumIngotFurnaces", "smelting",
                    new String[]{},
                    "Block registry names of furnaces that turn ilmenite into TITANIUM INGOT.");
            titaniumNuggetFurnaces = cfg.getStringList("titaniumNuggetFurnaces", "smelting",
                    new String[]{"futuremc:blast_furnace"},
                    "Block registry names of furnaces that turn ilmenite into TITANIUM NUGGET.");
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cfg.hasChanged()) {
                cfg.save();
            }
        }
    }

    public static boolean listsContain(String[] list, String registryName) {
        if (list == null || registryName == null) {
            return false;
        }
        for (String s : list) {
            if (s != null && s.trim().equalsIgnoreCase(registryName)) {
                return true;
            }
        }
        return false;
    }
}

