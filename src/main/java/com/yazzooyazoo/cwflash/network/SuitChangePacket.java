package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: play the animation of a suit growing out of a ring, or shrinking into one. */
public record SuitChangePacket(int playerId, boolean puttingOn) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(playerId);
        buffer.writeBoolean(puttingOn);
    }

    public static SuitChangePacket decode(FriendlyByteBuf buffer) {
        return new SuitChangePacket(buffer.readVarInt(), buffer.readBoolean());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSuitChange(this));
    }
}
