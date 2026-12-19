package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A wave of force from the hands. It throws back whatever is in front, turns arrows around and shatters glass.
 * Aimed at the ground it throws the user into the air instead, or breaks their fall.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public class AbilityShockwave extends ResonanceAbility {
    private static final double WIDTH = Math.cos(Math.toRadians(35));
    private static final float AIMED_DOWN = 60;
    private static final int XP = 6;

    private static final int LAUNCH_GRACE_TICKS = 20;

    /** Players in the air because of their own shockwave, who won't be hurt when they land, and when they were launched. */
    private static final Map<EntityPlayer, Integer> LAUNCHED = new WeakHashMap<>();

    public AbilityShockwave(EntityLivingBase entity) {
        super(entity, 1);
    }

    @Override
    boolean use(EntityPlayerMP player) {
        int level = Resonance.level(player);
        double range = 7 + level * 0.5;
        boolean hitSomething = push(player, range, level);
        if (CWConfig.shockwaveBreaksGlass) {
            hitSomething |= shatterGlass(player, range);
        }
        if (player.rotationPitch > AIMED_DOWN && !player.capabilities.isFlying) {
            player.motionY = 0.8 + level * 0.06;
            player.velocityChanged = true;
            player.fallDistance = 0;
            LAUNCHED.put(player, player.ticksExisted);
        }
        ModNetwork.showShockwave(player, range);
        player.world.playSound(null, player.getPosition(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.5F, 1.8F);
        player.world.playSound(null, player.getPosition(), SoundEvents.BLOCK_NOTE_BASS, SoundCategory.PLAYERS, 1.0F, 0.5F);
        if (hitSomething) {
            Resonance.practise(player, XP);
        }
        return true;
    }

    private static boolean push(EntityPlayerMP player, double range, int level) {
        Vec3d look = player.getLookVec();
        DamageSource source = new EntityDamageSource("cwflash.shockwave", player);
        boolean pushed = false;
        for (Entity target : player.world.getEntitiesWithinAABBExcludingEntity(player, player.getEntityBoundingBox().grow(range))) {
            Vec3d center = target.getEntityBoundingBox().getCenter();
            if (!inWave(player, center, range) || target instanceof EntityHanging || target instanceof EntityArmorStand
                    || target == player.getRidingEntity() || !player.canEntityBeSeen(target)) {
                continue;
            }
            if (target instanceof EntityLivingBase
                    && !target.attackEntityFrom(source, (float) (CWConfig.shockwaveDamage + level * 0.4))) {
                continue;
            }
            if (target instanceof IProjectile) {
                turnAround(player, target, look);
            } else {
                double force = 1.6 - center.distanceTo(player.getPositionEyes(1)) / range;
                target.addVelocity(look.x * force, look.y * force * 0.5 + 0.35, look.z * force);
            }
            target.velocityChanged = true;
            pushed = true;
        }
        return pushed;
    }

    private static void turnAround(EntityPlayerMP player, Entity projectile, Vec3d look) {
        double speed = Math.max(1, new Vec3d(projectile.motionX, projectile.motionY, projectile.motionZ).lengthVector());
        if (projectile instanceof EntityArrow) {
            ((EntityArrow) projectile).shootingEntity = player;
        }
        ((IProjectile) projectile).shoot(look.x, look.y, look.z, (float) speed, 0);
    }

    private static boolean inWave(EntityPlayer player, Vec3d point, double range) {
        Vec3d way = point.subtract(player.getPositionEyes(1));
        return way.lengthVector() <= range && way.normalize().dotProduct(player.getLookVec()) >= WIDTH;
    }

    /** Nearest first, so that glass behind other glass is reached too. Protected areas stay protected. */
    private static boolean shatterGlass(EntityPlayerMP player, double range) {
        World world = player.world;
        Vec3d eyes = player.getPositionEyes(1);
        BlockPos center = new BlockPos(eyes);
        int reach = (int) Math.ceil(range);
        List<BlockPos> glass = new ArrayList<>();
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-reach, -reach, -reach), center.add(reach, reach, reach))) {
            if (inWave(player, new Vec3d(pos).addVector(0.5, 0.5, 0.5), range) && world.getBlockState(pos).getMaterial() == Material.GLASS) {
                glass.add(pos);
            }
        }
        glass.sort(Comparator.comparingDouble(pos -> pos.distanceSq(eyes.x, eyes.y, eyes.z)));

        boolean shattered = false;
        for (BlockPos pos : glass) {
            RayTraceResult first = world.rayTraceBlocks(eyes, new Vec3d(pos).addVector(0.5, 0.5, 0.5), false, true, false);
            if ((first == null || first.getBlockPos().equals(pos)) && world.isBlockModifiable(player, pos)
                    && player.canPlayerEdit(pos, EnumFacing.UP, player.getHeldItemMainhand())
                    && ForgeHooks.onBlockBreakEvent(world, player.interactionManager.getGameType(), player, pos) != -1) {
                shattered |= world.destroyBlock(pos, false);
            }
        }
        return shattered;
    }

    @SubscribeEvent
    public static void landSafely(LivingFallEvent event) {
        if (event.getEntity() instanceof EntityPlayer && LAUNCHED.remove(event.getEntity()) != null) {
            event.setCanceled(true);
        }
    }

    /** Landing in water or on a ladder has no fall event, so the protection is taken away here. */
    @SubscribeEvent
    public static void endLaunch(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase == TickEvent.Phase.END && !player.world.isRemote && LAUNCHED.containsKey(player)
                && Math.abs(player.ticksExisted - LAUNCHED.get(player)) > LAUNCH_GRACE_TICKS
                && (player.onGround || player.isInWater() || player.isOnLadder())) {
            LAUNCHED.remove(player);
        }
    }
}
