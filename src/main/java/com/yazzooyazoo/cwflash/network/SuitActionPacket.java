package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.suit.SuitAction;
import com.yazzooyazoo.cwflash.suit.SuitControls;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: the player pressed a suit key. */
public record SuitActionPacket(SuitAction action) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(action);
    }

    public static SuitActionPacket decode(FriendlyByteBuf buffer) {
        return new SuitActionPacket(buffer.readEnum(SuitAction.class));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null && player.isAlive() && !player.isSpectator()) {
            SuitControls.perform(player, action);
        }
    }
}
