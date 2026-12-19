package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Keeps the newest things that happened in each dimension. Forgotten when the server stops. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class PastRecorder {
    private static final int MOMENTS_PER_DIMENSION = 5000;
    private static final int MOST_SHOWN = 64;

    private static final Map<Integer, Deque<Moment>> PAST = new HashMap<>();

    /** What happened within this distance of a place, newest first. */
    static List<Moment> near(World world, BlockPos center, int radius) {
        List<Moment> found = new ArrayList<>();
        Iterator<Moment> newestFirst = PAST.getOrDefault(world.provider.getDimension(), new ArrayDeque<>()).descendingIterator();
        while (newestFirst.hasNext() && found.size() < MOST_SHOWN) {
            Moment moment = newestFirst.next();
            if (moment.pos.distanceSq(center) <= radius * radius) {
                found.add(moment);
            }
        }
        return found;
    }

    private static void remember(World world, Moment moment) {
        Deque<Moment> past = PAST.computeIfAbsent(world.provider.getDimension(), dimension -> new ArrayDeque<>());
        past.addLast(moment);
        if (past.size() > MOMENTS_PER_DIMENSION) {
            past.removeFirst();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordBroken(BlockEvent.BreakEvent event) {
        if (!event.getWorld().isRemote) {
            remember(event.getWorld(), Moment.block(Moment.Kind.BROKEN, event.getWorld(), event.getPos(), event.getState(),
                    event.getPlayer().getDisplayName()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordPlaced(BlockEvent.PlaceEvent event) {
        if (!event.getWorld().isRemote) {
            remember(event.getWorld(), Moment.block(Moment.Kind.PLACED, event.getWorld(), event.getPos(), event.getPlacedBlock(),
                    event.getPlayer().getDisplayName()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordExplosion(ExplosionEvent.Detonate event) {
        World world = event.getWorld();
        EntityLivingBase cause = event.getExplosion().getExplosivePlacedBy();
        ITextComponent who = cause == null ? new TextComponentTranslation("message.cwflash.moment.explosion") : cause.getDisplayName();
        for (BlockPos pos : event.getAffectedBlocks()) {
            IBlockState state = world.getBlockState(pos);
            if (!world.isRemote && !state.getBlock().isAir(state, world, pos)) {
                remember(world, Moment.block(Moment.Kind.EXPLODED, world, pos.toImmutable(), state, who));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordDeath(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        BlockPos pos = entity.getPosition();
        EchoBody body = entity.world.isRemote ? null : EchoBody.of(entity, entity.getPositionVector(), true);
        if (body != null) {
            remember(entity.world, Moment.death(entity.world, pos, body, event.getEntityLiving().getCombatTracker().getDeathMessage()));
        }
    }

    public static void forgetEverything() {
        PAST.clear();
    }

    private PastRecorder() {}
}
