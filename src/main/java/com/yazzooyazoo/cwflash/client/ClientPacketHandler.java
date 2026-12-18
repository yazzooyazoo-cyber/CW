package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.network.LightningPacket;
import com.yazzooyazoo.cwflash.network.SuitChangePacket;
import com.yazzooyazoo.cwflash.network.SyncPowerPacket;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;

/** Applies messages from the server on the player's own game. */
public final class ClientPacketHandler {
    public static void handleSyncPower(SyncPowerPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(packet.playerId()) instanceof Player player) {
            PlayerPower.get(player).ifPresent(slot -> slot.deserializeNBT(packet.power()));
        }
    }

    public static void handleLightning(LightningPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(packet.throwerId()) instanceof Player player) {
            PlayerPower.find(player, SpeedsterPower.class).ifPresent(speedster ->
                    LightningRenderer.addThrownBolt(packet.from(), packet.to(), speedster.getStyle()));
        }
    }

    public static void handleSuitChange(SuitChangePacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(packet.playerId()) instanceof Player player) {
            SuitAnimations.start(player, packet.puttingOn());
        }
    }

    private ClientPacketHandler() {}
}
