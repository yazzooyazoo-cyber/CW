package com.yazzooyazoo.cwflash.resonance.breach;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModSounds;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.resonance.OpenVision;
import com.yazzooyazoo.cwflash.resonance.Resonance;
import com.yazzooyazoo.cwflash.resonance.Targeting;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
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
    private static final int FLOOR_SEARCH = 2;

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
     * breaches closes both instead. While having a vision, skilled players open one right here that leads into it.
     * Returns whether anything happened.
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
        OpenVision vision = OpenVision.of(player);
        if (vision != null && !player.isSneaking() && Resonance.level(player) >= Resonance.BREACH_TO_VISION_LEVEL) {
            return intoVision(player, vision);
        }
        Breach breach = player.isSneaking() ? flat(player, eyes, end, hit) : hit == null ? null : upright(player, hit);
        if (breach == null) {
            Resonance.tell(player, hit == null ? "breach.too_far" : "breach.no_room");
            return false;
        }
        open(player, breach);
        return true;
    }

    private static boolean intoVision(EntityPlayerMP player, OpenVision vision) {
        if (vision.getWorld() != player.world && !CWConfig.breachBetweenDimensions) {
            Resonance.tell(player, "breach.other_dimension");
            return false;
        }
        if (vision.isOfPlayer() && !CWConfig.breachToPlayers) {
            Resonance.tell(player, "breach.not_to_players");
            return false;
        }
        Breach near = inFrontOf(player);
        Breach far = near == null ? null : nextTo(player, vision.getWorld(), vision.getPlace(), !near.first);
        if (far == null) {
            Resonance.tell(player, "breach.no_room");
            return false;
        }
        close(player.getUniqueID());
        open(player, far);
        open(player, near);
        OpenVision.end(player);
        ModNetwork.endScene(player);
        Resonance.tell(player, "breach.into_vision", vision.getName());
        return true;
    }

    /** Standing a few steps ahead of the player, or closer if something is in the way. */
    private static Breach inFrontOf(EntityPlayerMP player) {
        EnumFacing ahead = player.getHorizontalFacing();
        for (int steps = 3; steps >= 1; steps--) {
            BlockPos feet = new BlockPos(player.posX, player.posY + 0.5, player.posZ).offset(ahead, steps);
            if (isFree(player.world, feet) && isFree(player.world, feet.up())) {
                return create(player, player.world, standingAt(feet), ahead.getOpposite(), true);
            }
        }
        return null;
    }

    /** The closest place to stand near someone, but not on top of them, facing them. */
    private static Breach nextTo(EntityPlayerMP player, World world, Vec3d place, boolean first) {
        BlockPos center = new BlockPos(place.addVector(0, 0.1, 0));
        BlockPos best = null;
        for (BlockPos feet : BlockPos.getAllInBox(center.add(-4, -2, -4), center.add(4, 2, 4))) {
            double distance = feet.distanceSq(center);
            if (distance >= 4 && (best == null || distance < best.distanceSq(center)) && isFree(world, feet) && isFree(world, feet.up())
                    && !isFree(world, feet.down()) && !world.getBlockState(feet.down()).getMaterial().isLiquid()
                    && world.rayTraceBlocks(standingAt(feet), place.addVector(0, 1.2, 0), false, true, false) == null) {
                best = feet;
            }
        }
        if (best == null) {
            return null;
        }
        Vec3d way = place.subtract(standingAt(best));
        return create(player, world, standingAt(best), EnumFacing.getFacingFromVector((float) way.x, 0, (float) way.z), first);
    }

    private static Vec3d standingAt(BlockPos feet) {
        return new Vec3d(feet.getX() + 0.5, feet.getY() + Breach.HALF_HEIGHT, feet.getZ() + 0.5);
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
        if (hit.sideHit.getAxis().isHorizontal()) {
            feet = dropToFloor(world, feet);
        }
        if (!isFree(world, feet) || !isFree(world, feet.up())) {
            return null;
        }
        boolean onWall = hit.sideHit.getAxis().isHorizontal();
        EnumFacing facing = onWall ? hit.sideHit : player.getHorizontalFacing().getOpposite();
        double back = onWall ? GAP_TO_WALL - 0.5 : 0;
        Vec3d middle = new Vec3d(feet.getX() + 0.5 + facing.getFrontOffsetX() * back, feet.getY() + Breach.HALF_HEIGHT,
                feet.getZ() + 0.5 + facing.getFrontOffsetZ() * back);
        return create(player, world, middle, facing, isNextFirst(player));
    }

    /** The place above the floor, if that is at most a few blocks down. Otherwise the same place. */
    private static BlockPos dropToFloor(World world, BlockPos feet) {
        BlockPos lower = feet;
        for (int i = 0; i < FLOOR_SEARCH && isFree(world, lower.down()); i++) {
            lower = lower.down();
        }
        return isFree(world, lower.down()) ? feet : lower;
    }

    private static Breach flat(EntityPlayerMP player, Vec3d eyes, Vec3d end, RayTraceResult hit) {
        EntityLivingBase victim = Targeting.livingBetween(player, eyes, end);
        if (victim != null) {
            return create(player, player.world, new Vec3d(victim.posX, victim.posY + GAP_TO_WALL, victim.posZ), EnumFacing.UP, isNextFirst(player));
        }
        if (hit == null || hit.sideHit.getAxis().isHorizontal() || !isFree(player.world, hit.getBlockPos().offset(hit.sideHit))) {
            return null;
        }
        return create(player, player.world, hit.hitVec.addVector(0, hit.sideHit.getFrontOffsetY() * GAP_TO_WALL, 0), hit.sideHit, isNextFirst(player));
    }

    private static boolean isFree(World world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionBoundingBox(world, pos) == null && !world.getBlockState(pos).getMaterial().isLiquid();
    }

    private static Breach create(EntityPlayerMP player, World world, Vec3d pos, EnumFacing facing, boolean first) {
        return new Breach(player.getUniqueID(), world.provider.getDimension(), pos, facing, first);
    }

    /** The two ends of a pair have different colours. */
    private static boolean isNextFirst(EntityPlayerMP player) {
        List<Breach> pair = of(player);
        return pair.isEmpty() || !pair.get(pair.size() - 1).first;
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
        playSound(breach, ModSounds.BREACH_OPEN);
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
            playSound(breach, ModSounds.BREACH_CLOSE);
        }
        if (breach.other != null) {
            breach.other.other = null;
            breach.other = null;
        }
    }

    private static void playSound(Breach breach, SoundEvent sound) {
        World world = DimensionManager.getWorld(breach.dimension);
        if (world != null) {
            world.playSound(null, breach.pos.x, breach.pos.y, breach.pos.z, sound, SoundCategory.PLAYERS, 1, 1);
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
