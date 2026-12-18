package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.ClientPacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the current power of one player. */
public record SyncPowerPacket(int playerId, CompoundTag power) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(playerId);
        buffer.writeNbt(power);
    }

    public static SyncPowerPacket decode(FriendlyByteBuf buffer) {
        return new SyncPowerPacket(buffer.readVarInt(), buffer.readNbt());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        // Client classes do not exist on a dedicated server, so they are only touched from inside this lambda.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSyncPower(this));
    }
}
