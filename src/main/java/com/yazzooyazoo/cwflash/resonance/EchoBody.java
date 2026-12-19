package com.yazzooyazoo.cwflash.resonance;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import java.util.UUID;

/** Enough about a player or mob to draw a still copy of them in a vision. */
public final class EchoBody {
    /** Tells bodies apart when a vision is updated. */
    public final int entityId;
    /** The player's id, or null for a mob. */
    public final UUID player;
    /** The player's name, or the kind of mob. */
    public final String type;
    public final Vec3d offset;
    public final float yaw;
    /** Whether this is who the vision is about. */
    public final boolean target;

    private EchoBody(int entityId, UUID player, String type, Vec3d offset, float yaw, boolean target) {
        this.entityId = entityId;
        this.player = player;
        this.type = type;
        this.offset = offset;
        this.yaw = yaw;
        this.target = target;
    }

    /** Returns null for things that can't be drawn this way. The position is stored relative to the origin. */
    static EchoBody of(Entity entity, Vec3d origin, boolean target) {
        Vec3d offset = entity.getPositionVector().subtract(origin);
        if (entity instanceof EntityPlayer) {
            return new EchoBody(entity.getEntityId(), ((EntityPlayer) entity).getGameProfile().getId(), entity.getName(), offset, entity.rotationYaw, target);
        }
        return EntityList.getKey(entity) == null ? null
                : new EchoBody(entity.getEntityId(), null, EntityList.getKey(entity).toString(), offset, entity.rotationYaw, target);
    }

    public void write(ByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeBoolean(player != null);
        if (player != null) {
            buffer.writeLong(player.getMostSignificantBits());
            buffer.writeLong(player.getLeastSignificantBits());
        }
        ByteBufUtils.writeUTF8String(buffer, type);
        buffer.writeFloat((float) offset.x);
        buffer.writeFloat((float) offset.y);
        buffer.writeFloat((float) offset.z);
        buffer.writeFloat(yaw);
        buffer.writeBoolean(target);
    }

    public static EchoBody read(ByteBuf buffer) {
        int entityId = buffer.readInt();
        UUID player = buffer.readBoolean() ? new UUID(buffer.readLong(), buffer.readLong()) : null;
        return new EchoBody(entityId, player, ByteBufUtils.readUTF8String(buffer),
                new Vec3d(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()), buffer.readFloat(), buffer.readBoolean());
    }
}
