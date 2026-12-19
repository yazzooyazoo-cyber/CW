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

/** Server to client: something to draw that only needs a place, who it is about and one number. */
public class EffectMessage implements IMessage {
    public enum Effect {
        /** The number is how far it spreads. */
        QUAKE,
        /** The number is how many ticks it lasts. */
        DISCORD,
        DANGER
    }

    private Effect effect;
    private int entityId;
    private Vec3d pos;
    private float amount;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public EffectMessage() {}

    EffectMessage(Effect effect, Entity entity, float amount) {
        this.effect = effect;
        this.entityId = entity.getEntityId();
        this.pos = entity.getPositionVector();
        this.amount = amount;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        effect = Effect.values()[buffer.readByte()];
        entityId = buffer.readInt();
        pos = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        amount = buffer.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(effect.ordinal());
        buffer.writeInt(entityId);
        buffer.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z);
        buffer.writeFloat(amount);
    }

    public static class Handler implements IMessageHandler<EffectMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(EffectMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> Visions.showEffect(message.effect, message.entityId, message.pos, message.amount));
            return null;
        }
    }
}
