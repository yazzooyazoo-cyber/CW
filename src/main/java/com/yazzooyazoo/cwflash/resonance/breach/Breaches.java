package com.yazzooyazoo.cwflash.resonance.breach;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.resonance.Resonance;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Every open breach on the server. Each player can have two, and they lead to each other. Opening a third closes
 * the oldest. The entities players see are only made while that place is loaded, and are never saved.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class Breaches {
    private static final double GAP_TO_WALL = 0.1;

    private static final Map<UUID, List<Breach>> OPEN = new HashMap<>();

    public static List<Breach> in(World world) {
        List<Breach> found = new ArrayList<>();
        for (List<Breach> pair : OPEN.values()) {
            for (Breach breach : pair) {
                if (breach.dimension == world.provider.getDimension()) {
                    found.add(breach);
                }
            }
        }
        return found;
    }

    public static List<Breach> of(EntityPlayerMP player) {
        return OPEN.computeIfAbsent(player.getUniqueID(), id -> new ArrayList<>(2));
    }

    /**
     * Opens a breach where the player is looking: in front of a wall, or standing on the floor. While sneaking it
     * lies flat on the floor, right under the feet of whoever they are looking at. Looking at one of their own
     * breaches closes both instead. Returns whether anything happened.
     */
    public static boolean use(EntityPlayerMP player) {
        Vec3d eyes = player.getPositionEyes(1);
        Vec3d far = eyes.add(player.getLookVec().scale(CWConfig.breachRange));
        RayTraceResult hit = player.world.rayTraceBlocks(eyes, far, false, true, false);
        Vec3d end = hit == null ? far : hit.hitVec;

        if (isLookingAtOwn(player, eyes, end)) {
            close(player.getUniqueID());
            Resonance.tell(player, "breach.closed");
            return true;
        }
        Breach breach = player.isSneaking() ? flat(player, eyes, end, hit) : hit == null ? null : upright(player, hit);
        if (breach == null) {
            Resonance.tell(player, hit == null ? "breach.too_far" : "breach.no_room");
            return false;
        }
        open(player, breach);
        return true;
    }

    private static boolean isLookingAtOwn(EntityPlayerMP player, Vec3d eyes, Vec3d end) {
        for (Breach breach : of(player)) {
            if (breach.dimension == player.dimension && breach.opening().calculateIntercept(eyes, end) != null) {
                return true;
            }
        }
        return false;
    }

    private static Breach upright(EntityPlayerMP player, RayTraceResult hit) {
        World world = player.world;
        BlockPos feet = hit.getBlockPos().offset(hit.sideHit);
        if (hit.sideHit == EnumFacing.DOWN || !isFree(world, feet.up())) {
            feet = feet.down();
        }
        if (!isFree(world, feet) || !isFree(world, feet.up())) {
            return null;
        }
        boolean onWall = hit.sideHit.getAxis().isHorizontal();
        EnumFacing facing = onWall ? hit.sideHit : player.getHorizontalFacing().getOpposite();
        double back = onWall ? GAP_TO_WALL - 0.5 : 0;
        Vec3d middle = new Vec3d(feet.getX() + 0.5 + facing.getFrontOffsetX() * back, feet.getY() + Breach.HALF_HEIGHT,
                feet.getZ() + 0.5 + facing.getFrontOffsetZ() * back);
        return create(player, middle, facing);
    }

    private static Breach flat(EntityPlayerMP player, Vec3d eyes, Vec3d end, RayTraceResult hit) {
        EntityLivingBase victim = lookedAt(player, eyes, end);
        if (victim != null) {
            return create(player, new Vec3d(victim.posX, victim.posY + GAP_TO_WALL, victim.posZ), EnumFacing.UP);
        }
        if (hit == null || hit.sideHit.getAxis().isHorizontal() || !isFree(player.world, hit.getBlockPos().offset(hit.sideHit))) {
            return null;
        }
        return create(player, hit.hitVec.addVector(0, hit.sideHit.getFrontOffsetY() * GAP_TO_WALL, 0), hit.sideHit);
    }

    private static EntityLivingBase lookedAt(EntityPlayerMP player, Vec3d eyes, Vec3d end) {
        EntityLivingBase nearest = null;
        for (EntityLivingBase living : player.world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(eyes.x, eyes.y, eyes.z, end.x, end.y, end.z).grow(1))) {
            if (living != player && living.getEntityBoundingBox().grow(0.2).calculateIntercept(eyes, end) != null
                    && (nearest == null || living.getDistanceSq(player) < nearest.getDistanceSq(player))) {
                nearest = living;
            }
        }
        return nearest;
    }

    private static boolean isFree(World world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionBoundingBox(world, pos) == null && !world.getBlockState(pos).getMaterial().isLiquid();
    }

    private static Breach create(EntityPlayerMP player, Vec3d pos, EnumFacing facing) {
        List<Breach> pair = of(player);
        boolean first = pair.isEmpty() || !pair.get(pair.size() - 1).first;
        return new Breach(player.getUniqueID(), player.dimension, pos, facing, first);
    }

    private static void open(EntityPlayerMP player, Breach breach) {
        List<Breach> pair = of(player);
        if (pair.size() == 2) {
            remove(pair.remove(0));
        }
        Breach other = pair.isEmpty() ? null : pair.get(0);
        if (other != null && other.dimension != breach.dimension && !CWConfig.breachBetweenDimensions) {
            remove(pair.remove(0));
            other = null;
        }
        pair.add(breach);
        breach.closesAt = player.mcServer.getWorld(0).getTotalWorldTime() + CWConfig.breachSeconds * 20L;
        breach.other = other;
        if (other != null) {
            other.other = breach;
            other.closesAt = breach.closesAt;
        }
        player.world.playSound(null, breach.pos.x, breach.pos.y, breach.pos.z, SoundEvents.ENTITY_ILLAGER_PREPARE_MIRROR, SoundCategory.PLAYERS, 1.0F, 0.7F);
        Resonance.tell(player, other == null ? "breach.first" : "breach.linked");
    }

    private static void close(UUID owner) {
        for (Breach breach : OPEN.getOrDefault(owner, new ArrayList<>())) {
            remove(breach);
        }
        OPEN.remove(owner);
    }

    private static void remove(Breach breach) {
        if (breach.entity != null) {
            breach.entity.setDead();
        }
        if (breach.other != null) {
            breach.other.other = null;
            breach.other = null;
        }
    }

    @SubscribeEvent
    public static void update(TickEvent.ServerTickEvent event) {
        WorldServer overworld = DimensionManager.getWorld(0);
        if (event.phase != TickEvent.Phase.END || overworld == null) {
            return;
        }
        long time = overworld.getTotalWorldTime();
        for (List<Breach> pair : new ArrayList<>(OPEN.values())) {
            for (Breach breach : new ArrayList<>(pair)) {
                if (time >= breach.closesAt) {
                    remove(breach);
                    pair.remove(breach);
                } else {
                    show(breach);
                }
            }
        }
        OPEN.values().removeIf(List::isEmpty);
    }

    /** Puts the visible part into the world if its place is loaded and it isn't there yet. */
    private static void show(Breach breach) {
        WorldServer world = DimensionManager.getWorld(breach.dimension);
        if (world == null || !world.isBlockLoaded(new BlockPos(breach.pos))) {
            return;
        }
        if (breach.entity == null || breach.entity.isDead || breach.entity.world != world || !world.loadedEntityList.contains(breach.entity)) {
            breach.entity = new EntityBreach(world, breach);
            world.spawnEntity(breach.entity);
        }
    }

    public static void forgetEverything() {
        OPEN.clear();
    }

    private Breaches() {}
}
