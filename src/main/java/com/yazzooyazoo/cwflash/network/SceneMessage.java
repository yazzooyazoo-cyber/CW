package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.resonance.Visions;
import com.yazzooyazoo.cwflash.resonance.Scene;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Server to client: a vision of a place somewhere else. */
public class SceneMessage implements IMessage {
    private Scene scene;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public SceneMessage() {}

    SceneMessage(Scene scene) {
        this.scene = scene;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        scene = Scene.read(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        scene.write(buffer);
    }

    public static class Handler implements IMessageHandler<SceneMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(SceneMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> Visions.showScene(message.scene));
            return null;
        }
    }
}
