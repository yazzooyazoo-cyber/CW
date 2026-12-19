package com.yazzooyazoo.cwflash.resonance.breach;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** Moves things from one end of a breach to the other. They keep their speed, but it points out of the other end. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class BreachTravel {
    private static final int TICKS_BEFORE_RETURN = 20;
    private static final double SLOWEST = 0.3;
    private static final double SLOWEST_UPWARDS = 0.65;
    private static final double GRAVITY = 0.08;

    /** How far someone fell before landing in a breach, until it takes them. */
    private static final Map<Entity, Float> FALLEN_IN = new WeakHashMap<>();

    static boolean canTravel(Entity entity) {
        return entity.isEntityAlive() && entity.timeUntilPortal <= 0 && entity.isNonBoss()
                && !entity.isRiding() && !entity.isBeingRidden()
                && !(entity instanceof EntityBreach) && !(entity instanceof EntityHanging)
                && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator());
    }

    static void send(Entity entity, Breach from, Breach to) {
        double speed = speedOf(entity, from);
        Vec3d motion = new Vec3d(to.facing.getDirectionVec()).scale(Math.max(speed, SLOWEST));
        float yaw = turn(entity.rotationYaw, from.facing, to.facing);
        if (to.facing == EnumFacing.UP) {
            // Out of a hole in the floor: up, and a little forwards so that they don't fall back in
            Vec3d ahead = Vec3d.fromPitchYaw(0, yaw).scale(0.25);
            motion = new Vec3d(ahead.x, Math.max(speed, SLOWEST_UPWARDS), ahead.z);
        }
        Vec3d place = placeFor(entity, to);

        playSound(entity);
        Entity moved = entity;
        if (from.dimension != to.dimension) {
            moved = entity.changeDimension(to.dimension, (world, traveller, oldYaw) ->
                    traveller.setLocationAndAngles(place.x, place.y, place.z, yaw, traveller.rotationPitch));
            if (moved == null) {
                return;
            }
        }
        if (moved instanceof EntityPlayerMP) {
            ((EntityPlayerMP) moved).connection.setPlayerLocation(place.x, place.y, place.z, yaw, moved.rotationPitch);
        } else {
            moved.setLocationAndAngles(place.x, place.y, place.z, yaw, moved.rotationPitch);
        }
        moved.motionX = motion.x;
        moved.motionY = motion.y;
        moved.motionZ = motion.z;
        moved.velocityChanged = true;
        moved.fallDistance = 0;
        moved.timeUntilPortal = TICKS_BEFORE_RETURN;
        playSound(moved);
    }

    /** Falling into an opening doesn't hurt, because there is nothing there to land on. */
    @SubscribeEvent
    public static void fallIn(LivingFallEvent event) {
        Entity entity = event.getEntity();
        if (entity.world.isRemote || !canTravel(entity)) {
            return;
        }
        for (Breach breach : Breaches.in(entity.world)) {
            if (breach.facing == EnumFacing.UP && breach.other != null && entity.getEntityBoundingBox().intersects(breach.opening())) {
                FALLEN_IN.put(entity, event.getDistance());
                event.setCanceled(true);
                return;
            }
        }
    }

    /** The server isn't told how fast players move, so falling speed is worked out from how far they fell. */
    private static double speedOf(Entity entity, Breach from) {
        if (entity instanceof EntityPlayer) {
            float fallen = Math.max(entity.fallDistance, FALLEN_IN.getOrDefault(entity, 0F));
            FALLEN_IN.remove(entity);
            return from.facing == EnumFacing.UP ? Math.sqrt(2 * GRAVITY * fallen) : 0;
        }
        return new Vec3d(entity.motionX, entity.motionY, entity.motionZ).lengthVector();
    }

    /** Just in front of the opening, with their feet at the bottom of an upright one. */
    private static Vec3d placeFor(Entity entity, Breach to) {
        double away = entity.width / 2 + 0.3;
        switch (to.facing) {
            case UP:
                return to.pos;
            case DOWN:
                return to.pos.addVector(0, -entity.height - 0.1, 0);
            default:
                double feet = entity.height < Breach.HALF_HEIGHT ? -entity.height / 2 : -Breach.HALF_HEIGHT + 0.05;
                return to.pos.addVector(to.facing.getFrontOffsetX() * away, feet, to.facing.getFrontOffsetZ() * away);
        }
    }

    /** Walking straight in means walking straight out. */
    private static float turn(float yaw, EnumFacing from, EnumFacing to) {
        if (to.getAxis() == EnumFacing.Axis.Y) {
            return yaw;
        }
        float into = from.getAxis() == EnumFacing.Axis.Y ? yaw : from.getOpposite().getHorizontalAngle();
        return MathHelper.wrapDegrees(yaw - into + to.getHorizontalAngle());
    }

    private static void playSound(Entity entity) {
        entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, SoundEvents.ENTITY_ILLAGER_MIRROR_MOVE, SoundCategory.PLAYERS, 0.8F, 0.8F);
    }

    private BreachTravel() {}
}
