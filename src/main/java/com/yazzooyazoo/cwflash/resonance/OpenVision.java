package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.Speedsters;
import com.yazzooyazoo.cwflash.blur.BlurControl;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A vision a player is having right now. With the Echo Goggles it keeps following whoever it is about, and while it
 * lasts a breach can be opened straight into it.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class OpenVision {
    public static final int TICKS = 15 * 20;
    public static final int TICKS_BETWEEN_UPDATES = 5;
    private static final double SHARING_DISTANCE = 4;

    private static final Map<UUID, OpenVision> OPEN = new HashMap<>();

    private final List<EntityPlayerMP> viewers;
    private final ITextComponent name;
    /** Who it is about, or null when it is of a place. */
    private final Entity target;
    private int ticksLeft = TICKS;
    private World world;
    private Vec3d place;

    private OpenVision(List<EntityPlayerMP> viewers, ITextComponent name, World world, Vec3d place, Entity target) {
        this.viewers = viewers;
        this.name = name;
        this.world = world;
        this.place = place;
        this.target = target;
    }

    /** Starts a vision. Anyone standing close to a sneaking player is taken along. Returns how many came with them. */
    static int open(EntityPlayerMP player, ITextComponent name, World world, Vec3d place, Entity target) {
        List<EntityPlayerMP> viewers = new ArrayList<>();
        viewers.add(player);
        if (player.isSneaking()) {
            viewers.addAll(player.world.getEntitiesWithinAABB(EntityPlayerMP.class, player.getEntityBoundingBox().grow(SHARING_DISTANCE),
                    other -> other != player));
        }
        OpenVision vision = new OpenVision(viewers, name, world, place, target);
        OPEN.put(player.getUniqueID(), vision);
        vision.show(false);
        return viewers.size() - 1;
    }

    /** The vision this player is having, or null. */
    public static OpenVision of(EntityPlayer player) {
        return OPEN.get(player.getUniqueID());
    }

    public static void end(EntityPlayer player) {
        OPEN.remove(player.getUniqueID());
    }

    public World getWorld() {
        return world;
    }

    public Vec3d getPlace() {
        return place;
    }

    public boolean isOfPlayer() {
        return target instanceof EntityPlayer;
    }

    public ITextComponent getName() {
        return name;
    }

    /** Blurring and phasing speedsters can't be made out. */
    static boolean isHidden(Entity entity) {
        return entity instanceof EntityPlayer && (BlurControl.isBlurring((EntityPlayer) entity) || Speedsters.isPhasing((EntityPlayer) entity));
    }

    private void show(boolean update) {
        for (EntityPlayerMP viewer : viewers) {
            ModNetwork.showScene(viewer, Scene.around(world, place, name, target, viewer), update);
        }
    }

    @SubscribeEvent
    public static void update(TickEvent.PlayerTickEvent event) {
        OpenVision vision = event.player.world.isRemote || event.phase != TickEvent.Phase.END ? null : of(event.player);
        if (vision == null) {
            return;
        }
        if (--vision.ticksLeft <= 0) {
            end(event.player);
        } else if (vision.target != null && vision.ticksLeft % TICKS_BETWEEN_UPDATES == 0 && EchoGoggles.isWornBy(event.player)
                && vision.target.isEntityAlive() && !isHidden(vision.target)) {
            vision.world = vision.target.world;
            vision.place = vision.target.getPositionVector();
            vision.viewers.removeIf(viewer -> viewer.hasDisconnected());
            vision.show(true);
        }
    }

    public static void forgetEverything() {
        OPEN.clear();
    }
}
