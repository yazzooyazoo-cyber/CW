package com.yazzooyazoo.cwflash;

import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.resonance.AbilityDiscord;
import com.yazzooyazoo.cwflash.resonance.AbilityQuake;
import com.yazzooyazoo.cwflash.resonance.OpenVision;
import com.yazzooyazoo.cwflash.resonance.PastRecorder;
import com.yazzooyazoo.cwflash.resonance.breach.Breaches;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;

/**
 * An addon for Lucraft's SpeedsterHeroes. The suits, rings and speedster powers all come from that mod,
 * which has to be installed. Nothing from it is copied here.
 */
@Mod(modid = CWFlash.MOD_ID, name = "CWFlash", useMetadata = true,
        dependencies = "required-after:lucraftcore;required-after:speedsterheroes", acceptedMinecraftVersions = "[1.12.2]")
public class CWFlash {
    public static final String MOD_ID = "cwflash";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ModNetwork.register();
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        PastRecorder.forgetEverything();
        Breaches.forgetEverything();
        OpenVision.forgetEverything();
        AbilityQuake.forgetEverything();
        AbilityDiscord.forgetEverything();
    }

    /** Makes an id that belongs to this mod, e.g. {@code id("blur")} gives {@code cwflash:blur}. */
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
