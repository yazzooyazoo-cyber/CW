package com.yazzooyazoo.cwflash.resonance;

import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A copy of a small piece of the world and who is in it, to be drawn somewhere else. */
public final class Scene {
    public static final int RADIUS = 7;
    public static final int WIDTH = RADIUS * 2 + 1;
    /** How many layers of ground are kept under whoever a vision is about. */
    public static final int BELOW = 3;
    private static final int ABOVE_OUTSIDE = 7;
    /** Under a roof, everything above head height is left out so that you can see in. */
    private static final int ABOVE_INSIDE = 1;
    private static final int FULL_LIGHT = 15;
    private static final int DARKEST = 4;
    private static final int MOST_BODIES = 16;

    public final String name;
    /** The lowest corner, in the world it was copied from. */
    public final BlockPos corner;
    public final int height;
    public final int light;
    private final IBlockState[] blocks;
    /** Positions are relative to the corner. */
    public final List<EchoBody> bodies;

    private Scene(String name, BlockPos corner, int height, int light, IBlockState[] blocks, List<EchoBody> bodies) {
        this.name = name;
        this.corner = corner;
        this.height = height;
        this.light = light;
        this.blocks = blocks;
        this.bodies = bodies;
    }

    /** What is around a place, for a vision. The target may be null, when the vision is of a place. */
    static Scene around(World world, Vec3d place, ITextComponent name, Entity target, Entity viewer) {
        BlockPos center = new BlockPos(place.addVector(0, 0.1, 0));
        BlockPos corner = center.add(-RADIUS, -BELOW, -RADIUS);
        loadArea(world, corner);
        int height = BELOW + 1 + (world.canSeeSky(center.up()) ? ABOVE_OUTSIDE : ABOVE_INSIDE);
        return copy(world, corner, height, FULL_LIGHT, name.getUnformattedText(), target, viewer);
    }

    /** What can be seen when looking out of one end of a breach. */
    public static Scene outOf(World world, Vec3d opening, EnumFacing facing) {
        BlockPos start = new BlockPos(opening);
        BlockPos corner;
        int height;
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            height = 10;
            corner = start.add(-RADIUS, facing == EnumFacing.UP ? 0 : 1 - height, -RADIUS);
        } else {
            height = 9;
            corner = start.offset(facing, RADIUS).add(-RADIUS, -3, -RADIUS);
        }
        loadArea(world, corner);
        return copy(world, corner, height, Math.max(DARKEST, world.getLight(start)), "", null, null);
    }

    private static void loadArea(World world, BlockPos corner) {
        for (int x = corner.getX() >> 4; x <= corner.getX() + WIDTH - 1 >> 4; x++) {
            for (int z = corner.getZ() >> 4; z <= corner.getZ() + WIDTH - 1 >> 4; z++) {
                world.getChunkFromChunkCoords(x, z);
            }
        }
    }

    private static Scene copy(World world, BlockPos corner, int height, int light, String name, Entity target, Entity viewer) {
        IBlockState[] blocks = new IBlockState[WIDTH * height * WIDTH];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < blocks.length; i++) {
            pos.setPos(corner.getX() + i % WIDTH, corner.getY() + i / (WIDTH * WIDTH), corner.getZ() + i / WIDTH % WIDTH);
            blocks[i] = world.getBlockState(pos);
        }

        Vec3d origin = new Vec3d(corner);
        List<EchoBody> bodies = new ArrayList<>();
        EchoBody targetBody = target == null ? null : EchoBody.of(target, origin, true);
        if (targetBody != null) {
            bodies.add(targetBody);
        }
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(corner, corner.add(WIDTH, height, WIDTH)))) {
            EchoBody body = entity == target || entity.isInvisible() ? null : EchoBody.of(entity, origin, entity == viewer);
            if (body != null && bodies.size() < MOST_BODIES) {
                bodies.add(body);
            }
        }
        return new Scene(name, corner, height, light, blocks, bodies);
    }

    /** Returns null outside the scene. The position is relative to the corner. */
    public IBlockState getBlock(BlockPos pos) {
        if (pos.getX() < 0 || pos.getX() >= WIDTH || pos.getY() < 0 || pos.getY() >= height || pos.getZ() < 0 || pos.getZ() >= WIDTH) {
            return null;
        }
        return blocks[(pos.getY() * WIDTH + pos.getZ()) * WIDTH + pos.getX()];
    }

    public Iterable<BlockPos> positions() {
        return BlockPos.getAllInBox(0, 0, 0, WIDTH - 1, height - 1, WIDTH - 1);
    }

    /** Whether the blocks would look exactly the same, so that they don't have to be drawn again. */
    public boolean hasSameBlocks(Scene other) {
        return corner.equals(other.corner) && light == other.light && Arrays.equals(blocks, other.blocks);
    }

    public void write(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, name);
        buffer.writeLong(corner.toLong());
        buffer.writeByte(height);
        buffer.writeByte(light);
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
        BlockPos corner = BlockPos.fromLong(buffer.readLong());
        int height = buffer.readByte();
        int light = buffer.readByte();
        IBlockState[] blocks = new IBlockState[WIDTH * height * WIDTH];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = Block.getStateById(ByteBufUtils.readVarInt(buffer, 5));
        }
        List<EchoBody> bodies = new ArrayList<>();
        for (int i = buffer.readByte(); i > 0; i--) {
            bodies.add(EchoBody.read(buffer));
        }
        return new Scene(name, corner, height, light, blocks, bodies);
    }
}
