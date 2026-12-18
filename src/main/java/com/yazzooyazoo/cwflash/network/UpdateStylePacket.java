package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: the look a player chose on the customise screen. */
public record UpdateStylePacket(CompoundTag style) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeNbt(style);
    }

    public static UpdateStylePacket decode(FriendlyByteBuf buffer) {
        return new UpdateStylePacket(buffer.readNbt());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null || style == null) {
            return;
        }
        PlayerPower.find(player, SpeedsterPower.class).ifPresent(speedster -> {
            speedster.getStyle().load(style);
            speedster.markDirty();
        });
    }
}
