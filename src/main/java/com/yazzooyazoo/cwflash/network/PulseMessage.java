package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.resonance.Visions;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/** Server to client: everything a pulse felt. */
public class PulseMessage implements IMessage {
    public final List<Integer> living = new ArrayList<>();
    public final List<Integer> powered = new ArrayList<>();
    public final List<Vec3d> breaches = new ArrayList<>();

    public void addLiving(EntityLivingBase entity, boolean hasPower) {
        (hasPower ? powered : living).add(entity.getEntityId());
    }

    public void addBreach(Vec3d pos) {
        breaches.add(pos);
    }

    public int size() {
        return living.size() + powered.size() + breaches.size();
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        for (int i = buffer.readInt(); i > 0; i--) {
            living.add(buffer.readInt());
        }
        for (int i = buffer.readInt(); i > 0; i--) {
            powered.add(buffer.readInt());
        }
        for (int i = buffer.readInt(); i > 0; i--) {
            breaches.add(new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(living.size());
        living.forEach(buffer::writeInt);
        buffer.writeInt(powered.size());
        powered.forEach(buffer::writeInt);
        buffer.writeInt(breaches.size());
        for (Vec3d pos : breaches) {
            buffer.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z);
        }
    }

    public static class Handler implements IMessageHandler<PulseMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(PulseMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> Visions.showPulse(message));
            return null;
        }
    }
}
