package com.yazzooyazoo.cwflash.resonance;

import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A copy of a small piece of the world and who is in it, to be drawn as a model in front of the player. */
public final class Scene {
    public static final int RADIUS = 7;
    public static final int WIDTH = RADIUS * 2 + 1;
    private static final int BELOW = 3;
    private static final int ABOVE_OUTSIDE = 7;
    /** Under a roof, everything above head height is left out so that you can see in. */
    private static final int ABOVE_INSIDE = 1;
    private static final int MOST_BODIES = 16;

    public final String name;
    public final int height;
    private final IBlockState[] blocks;
    /** Positions are relative to the lowest corner of the scene. */
    public final List<EchoBody> bodies;

    private Scene(String name, int height, IBlockState[] blocks, List<EchoBody> bodies) {
        this.name = name;
        this.height = height;
        this.blocks = blocks;
        this.bodies = bodies;
    }

    /** The target may be null, when the vision is of a place. */
    static Scene capture(World world, Vec3d place, ITextComponent name, Entity target, Entity viewer) {
        BlockPos center = new BlockPos(place.addVector(0, 0.1, 0));
        world.getChunkFromBlockCoords(center);
        int height = BELOW + 1 + (world.canSeeSky(center.up()) ? ABOVE_OUTSIDE : ABOVE_INSIDE);
        BlockPos corner = center.add(-RADIUS, -BELOW, -RADIUS);

        IBlockState[] blocks = new IBlockState[WIDTH * height * WIDTH];
        for (int i = 0; i < blocks.length; i++) {
            BlockPos pos = corner.add(i % WIDTH, i / (WIDTH * WIDTH), i / WIDTH % WIDTH);
            blocks[i] = world.isBlockLoaded(pos) ? world.getBlockState(pos) : Blocks.AIR.getDefaultState();
        }

        List<EchoBody> bodies = new ArrayList<>();
        if (target != null) {
            bodies.add(EchoBody.of(target, new Vec3d(corner), true));
        }
        AxisAlignedBB box = new AxisAlignedBB(corner, corner.add(WIDTH, height, WIDTH));
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            EchoBody body = entity == target || entity.isInvisible() ? null : EchoBody.of(entity, new Vec3d(corner), entity == viewer);
            if (body != null && bodies.size() < MOST_BODIES) {
                bodies.add(body);
            }
        }
        bodies.removeAll(Collections.singleton(null));
        return new Scene(name.getUnformattedText(), height, blocks, bodies);
    }

    /** Returns null outside the scene. */
    public IBlockState getBlock(BlockPos pos) {
        if (pos.getX() < 0 || pos.getX() >= WIDTH || pos.getY() < 0 || pos.getY() >= height || pos.getZ() < 0 || pos.getZ() >= WIDTH) {
            return null;
        }
        return blocks[(pos.getY() * WIDTH + pos.getZ()) * WIDTH + pos.getX()];
    }

    public void write(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, name);
        buffer.writeByte(height);
        for (IBlockState state : blocks) {
            ByteBufUtils.writeVarInt(buffer, Block.getStateId(state), 5);
        }
        buffer.writeByte(bodies.size());
        for (EchoBody body : bodies) {
            body.write(buffer);
        }
    }

    public static Scene read(ByteBuf buffer) {
        String name = ByteBufUtils.readUTF8String(buffer);
        int height = buffer.readByte();
        IBlockState[] blocks = new IBlockState[WIDTH * height * WIDTH];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = Block.getStateById(ByteBufUtils.readVarInt(buffer, 5));
        }
        List<EchoBody> bodies = new ArrayList<>();
        for (int i = buffer.readByte(); i > 0; i--) {
            bodies.add(EchoBody.read(buffer));
        }
        return new Scene(name, height, blocks, bodies);
    }
}
