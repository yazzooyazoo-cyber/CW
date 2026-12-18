package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: a speedster threw lightning. Only for show, as the server has already done the damage. */
public record LightningPacket(int throwerId, Vec3 from, Vec3 to) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(throwerId);
        write(buffer, from);
        write(buffer, to);
    }

    public static LightningPacket decode(FriendlyByteBuf buffer) {
        return new LightningPacket(buffer.readVarInt(), read(buffer), read(buffer));
    }

    private static void write(FriendlyByteBuf buffer, Vec3 point) {
        buffer.writeDouble(point.x);
        buffer.writeDouble(point.y);
        buffer.writeDouble(point.z);
    }

    private static Vec3 read(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleLightning(this));
    }
}
