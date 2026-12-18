package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Things that happen on the player's own game while playing. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final float MAX_SPEEDSTER_FOV = 1.3F;

    @SubscribeEvent
    public static void sendKeyPresses(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || minecraft.player == null) {
            return;
        }
        ModKeys.KEYS.forEach((input, key) -> {
            while (key.consumeClick()) {
                ModNetwork.sendInput(input);
            }
        });
        ModKeys.SUIT_KEYS.forEach((action, key) -> {
            while (key.consumeClick()) {
                ModNetwork.sendSuitAction(action);
            }
        });
        while (ModKeys.CUSTOMISE.consumeClick()) {
            PlayerPower.find(minecraft.player, SpeedsterPower.class)
                    .ifPresent(speedster -> minecraft.setScreen(new SpeedsterStyleScreen(speedster.getStyle())));
        }
    }

    /** Minecraft widens the view with speed. Without a limit, high gears would stretch the whole screen. */
    @SubscribeEvent
    public static void limitFov(ComputeFovModifierEvent event) {
        PlayerPower.find(event.getPlayer(), SpeedsterPower.class)
                .filter(speedster -> speedster.getStats().isActive())
                .ifPresent(speedster -> event.setNewFovModifier(
                        Math.min(event.getNewFovModifier(), MAX_SPEEDSTER_FOV)));
    }

    private ClientEvents() {}
}
