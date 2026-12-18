package com.yazzooyazoo.cwflash;

import com.mojang.logging.LogUtils;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.power.ModPowers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/** The starting point of the mod. Forge creates this once while the game loads. */
@Mod(CWFlash.MOD_ID)
public class CWFlash {
    public static final String MOD_ID = "cwflash";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CWFlash(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();

        ModContent.register(modBus);
        ModPowers.register(modBus);
        ModNetwork.register();

        context.registerConfig(ModConfig.Type.SERVER, CWConfig.SPEC);
    }

    /** Makes an id that belongs to this mod, e.g. {@code id("speedster")} gives {@code cwflash:speedster}. */
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
