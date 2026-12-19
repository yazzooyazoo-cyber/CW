package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.client.resonance.BreachView;
import com.yazzooyazoo.cwflash.resonance.Scene;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Server to client: what is on the other side of a breach. */
public class BreachViewMessage implements IMessage {
    private static final int DAY_SKY = 0x9FC3FF;
    private static final int NIGHT_SKY = 0x05070D;
    private static final int NETHER_SKY = 0x330808;
    private static final int END_SKY = 0x161020;
    private static final float DARKEST_SKY = 11;

    private int breachId;
    private Vec3d end;
    private EnumFacing facing;
    private int sky;
    private Scene scene;

    /** Needed by Forge, which fills it in with {@link #fromBytes}. */
    public BreachViewMessage() {}

    BreachViewMessage(int breachId, World otherWorld, Vec3d end, EnumFacing facing) {
        this.breachId = breachId;
        this.end = end;
        this.facing = facing;
        scene = Scene.outOf(otherWorld, end, facing);
        sky = skyColor(otherWorld, new BlockPos(end));
    }

    private static int skyColor(World world, BlockPos pos) {
        switch (world.provider.getDimensionType()) {
            case NETHER:
                return NETHER_SKY;
            case THE_END:
                return END_SKY;
            default:
                float night = world.canSeeSky(pos) ? world.getSkylightSubtracted() / DARKEST_SKY : 1;
                int color = 0;
                for (int shift = 0; shift <= 16; shift += 8) {
                    int day = DAY_SKY >> shift & 255;
                    int dark = NIGHT_SKY >> shift & 255;
                    color |= (int) (day + (dark - day) * Math.min(1, night)) << shift;
                }
                return color;
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        breachId = buffer.readInt();
        end = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        facing = EnumFacing.getFront(buffer.readByte());
        sky = buffer.readInt();
        scene = Scene.read(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(breachId);
        buffer.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buffer.writeByte(facing.getIndex());
        buffer.writeInt(sky);
        scene.write(buffer);
    }

    public static class Handler implements IMessageHandler<BreachViewMessage, IMessage> {
        @Override
        @SideOnly(Side.CLIENT)
        public IMessage onMessage(BreachViewMessage message, MessageContext context) {
            Minecraft.getMinecraft().addScheduledTask(() ->
                    BreachView.receive(message.breachId, message.scene, message.end, message.facing, message.sky));
            return null;
        }
    }
}
