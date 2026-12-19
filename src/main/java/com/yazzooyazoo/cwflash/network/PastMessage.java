package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.resonance.Visions;
import com.yazzooyazoo.cwflash.resonance.Moment;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/** Server to client: a vision of what happened around here before. */
public class PastMessage implements IMessage {
    private List<Moment> moments = new ArrayList<>();

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public PastMessage() {}

    PastMessage(List<Moment> moments) {
        this.moments = moments;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        for (int i = buffer.readByte(); i > 0; i--) {
            moments.add(Moment.read(buffer));
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(moments.size());
        for (Moment moment : moments) {
            moment.write(buffer);
        }
    }

    public static class Handler implements IMessageHandler<PastMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(PastMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> Visions.showPast(message.moments));
            return null;
        }
    }
}
