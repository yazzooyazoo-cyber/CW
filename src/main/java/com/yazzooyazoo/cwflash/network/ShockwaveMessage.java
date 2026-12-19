package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.resonance.Visions;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Server to client: someone sent out a shockwave, so draw its rings. */
public class ShockwaveMessage implements IMessage {
    private Vec3d start;
    private float yaw;
    private float pitch;
    private float range;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public ShockwaveMessage() {}

    ShockwaveMessage(Entity from, double range) {
        start = from.getPositionEyes(1).addVector(0, -0.3, 0);
        yaw = from.rotationYaw;
        pitch = from.rotationPitch;
        this.range = (float) range;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        start = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        yaw = buffer.readFloat();
        pitch = buffer.readFloat();
        range = buffer.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z).writeFloat(yaw).writeFloat(pitch).writeFloat(range);
    }

    public static class Handler implements IMessageHandler<ShockwaveMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(ShockwaveMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> Visions.showShockwave(message.start, message.yaw, message.pitch, message.range));
            return null;
        }
    }
}
