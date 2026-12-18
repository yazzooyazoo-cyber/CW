package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registers keys and HUD elements while the game starts up. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        ModKeys.KEYS.values().forEach(event::register);
        event.register(ModKeys.CUSTOMISE);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("speedster", new SpeedsterHud());
    }

    private ClientSetup() {}
}
