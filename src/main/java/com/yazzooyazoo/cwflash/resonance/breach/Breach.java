package com.yazzooyazoo.cwflash.resonance.breach;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/** One opening. It is either upright, facing sideways, or flat, like a hole in a floor or ceiling. */
public final class Breach {
    /** Half the width of an opening, and half its height when upright. */
    public static final double HALF_WIDTH = 0.8;
    public static final double HALF_HEIGHT = 1.2;
    private static final double HALF_DEPTH = 0.2;

    final UUID owner;
    public final int dimension;
    /** The middle of the opening. */
    public final Vec3d pos;
    /** The side things come out of. */
    public final EnumFacing facing;
    /** Whether this was the first of the pair, which only changes its colour. */
    final boolean first;
    long closesAt;
    /** The opening at the other end, or null until there is one. */
    Breach other;
    EntityBreach entity;

    Breach(UUID owner, int dimension, Vec3d pos, EnumFacing facing, boolean first) {
        this.owner = owner;
        this.dimension = dimension;
        this.pos = pos;
        this.facing = facing;
        this.first = first;
    }

    /** The thin box that things fall or walk into. */
    AxisAlignedBB opening() {
        double x = facing.getAxis() == EnumFacing.Axis.X ? HALF_DEPTH : HALF_WIDTH;
        double y = facing.getAxis() == EnumFacing.Axis.Y ? HALF_DEPTH : HALF_HEIGHT;
        double z = facing.getAxis() == EnumFacing.Axis.Z ? HALF_DEPTH : HALF_WIDTH;
        return new AxisAlignedBB(pos.x - x, pos.y - y, pos.z - z, pos.x + x, pos.y + y, pos.z + z);
    }
}
