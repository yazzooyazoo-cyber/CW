package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.blur.BlurControl;
import com.yazzooyazoo.cwflash.hood.HoodControl;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: the player pressed a key. The server decides what happens. */
public class KeyMessage implements IMessage {
    public enum Key {
        HOOD, BLUR
    }

    private int key;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public KeyMessage() {}

    KeyMessage(Key key) {
        this.key = key.ordinal();
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        key = buffer.readByte();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(key);
    }

    public static class Handler implements IMessageHandler<KeyMessage, IMessage> {
        @Override
        public IMessage onMessage(KeyMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.isSpectator() || !player.isEntityAlive()) {
                    return;
                }
                if (message.key == Key.HOOD.ordinal()) {
                    HoodControl.toggle(player);
                } else if (message.key == Key.BLUR.ordinal()) {
                    BlurControl.toggle(player);
                }
            });
            return null;
        }
    }
}
