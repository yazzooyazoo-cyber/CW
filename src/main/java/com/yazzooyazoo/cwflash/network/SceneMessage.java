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

/** Server to client: a vision of a place somewhere else, or what changed in the one being shown. */
public class SceneMessage implements IMessage {
    /** Null to end the vision. */
    private Scene scene;
    private boolean update;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public SceneMessage() {}

    SceneMessage(Scene scene, boolean update) {
        this.scene = scene;
        this.update = update;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        update = buffer.readBoolean();
        scene = buffer.readBoolean() ? Scene.read(buffer) : null;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeBoolean(update);
        buffer.writeBoolean(scene != null);
        if (scene != null) {
            scene.write(buffer);
        }
    }

    public static class Handler implements IMessageHandler<SceneMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(SceneMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() -> Visions.showScene(message.scene, message.update));
            return null;
        }
    }
}
