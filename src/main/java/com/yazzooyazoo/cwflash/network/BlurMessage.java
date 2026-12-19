package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.BlurRenderer;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Server to client: a player started or stopped blurring. */
public class BlurMessage implements IMessage {
    private int playerId;
    private boolean blurring;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public BlurMessage() {}

    BlurMessage(int playerId, boolean blurring) {
        this.playerId = playerId;
        this.blurring = blurring;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        playerId = buffer.readInt();
        blurring = buffer.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(playerId);
        buffer.writeBoolean(blurring);
    }

    public static class Handler implements IMessageHandler<BlurMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(BlurMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> BlurRenderer.setBlurring(message.playerId, message.blurring));
            return null;
        }
    }
}
