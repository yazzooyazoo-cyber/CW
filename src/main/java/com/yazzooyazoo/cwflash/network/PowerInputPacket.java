package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.PowerInput;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: the player pressed a power key. The server decides what happens. */
public record PowerInputPacket(PowerInput input) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(input);
    }

    public static PowerInputPacket decode(FriendlyByteBuf buffer) {
        return new PowerInputPacket(buffer.readEnum(PowerInput.class));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        PlayerPower.get(player).ifPresent(slot -> {
            if (slot.getPower() != null) {
                slot.getPower().onInput(player, input);
                slot.syncIfChanged(player);
            }
        });
    }
}
