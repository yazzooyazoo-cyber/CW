package com.yazzooyazoo.cwflash.resonance;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

/** Working out who or what a player is looking at. */
public final class Targeting {
    /** The nearest living thing along a line, or null. */
    public static EntityLivingBase livingBetween(EntityPlayer player, Vec3d start, Vec3d end) {
        EntityLivingBase nearest = null;
        AxisAlignedBB around = new AxisAlignedBB(start.x, start.y, start.z, end.x, end.y, end.z).grow(1);
        for (EntityLivingBase living : player.world.getEntitiesWithinAABB(EntityLivingBase.class, around)) {
            if (living != player && living.isEntityAlive() && !(living instanceof EntityArmorStand)
                    && living.getEntityBoundingBox().grow(0.2).calculateIntercept(start, end) != null
                    && (nearest == null || living.getDistanceSq(player) < nearest.getDistanceSq(player))) {
                nearest = living;
            }
        }
        return nearest;
    }

    /** Who the player is looking at, if nothing solid is in the way, or null. */
    static EntityLivingBase lookedAt(EntityPlayer player, double range) {
        Vec3d eyes = player.getPositionEyes(1);
        Vec3d far = eyes.add(player.getLookVec().scale(range));
        RayTraceResult wall = player.world.rayTraceBlocks(eyes, far, false, true, false);
        return livingBetween(player, eyes, wall == null ? far : wall.hitVec);
    }

    /** Whether one player's server rules allow them to hurt this. */
    static boolean mayHurt(EntityPlayer player, EntityLivingBase target) {
        return !(target instanceof EntityPlayer) || player.canAttackPlayer((EntityPlayer) target) && !((EntityPlayer) target).capabilities.disableDamage;
    }

    private Targeting() {}
}
