package com.yazzooyazoo.cwflash.phasing;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.Speedsters;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Set;
import java.util.WeakHashMap;

/** Phasing while in a minecart takes every linked cart through obstacles on the track too. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class TrainPhasing {
    private static final double LINK_DISTANCE = 1.5;

    private static final Set<EntityMinecart> PHASING = Collections.newSetFromMap(new WeakHashMap<>());

    static boolean isPhasing(Entity cart) {
        return cart instanceof EntityMinecart && PHASING.contains(cart);
    }

    @SubscribeEvent
    public static void updateTrains(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.START || world.isRemote) {
            return;
        }
        PHASING.removeIf(cart -> cart.world == world);
        for (EntityPlayer player : world.playerEntities) {
            if (player.getRidingEntity() instanceof EntityMinecart && Speedsters.isPhasing(player)) {
                addTrain((EntityMinecart) player.getRidingEntity());
            }
        }
    }

    private static void addTrain(EntityMinecart first) {
        Deque<EntityMinecart> toCheck = new ArrayDeque<>();
        toCheck.add(first);
        int length = 0;
        while (!toCheck.isEmpty() && length < CWConfig.longestTrain) {
            EntityMinecart cart = toCheck.remove();
            if (!PHASING.add(cart)) {
                continue;
            }
            length++;
            // Where the rails are buried, the cart glides on instead of grinding to a halt.
            cart.onGround = false;
            toCheck.addAll(cart.world.getEntitiesWithinAABB(EntityMinecart.class, cart.getEntityBoundingBox().grow(LINK_DISTANCE)));
        }
    }

    /** Ignores anything in the way, but keeps the ground under the cart. */
    @SubscribeEvent
    public static void ignoreObstacles(GetCollisionBoxesEvent event) {
        Entity cart = event.getEntity();
        if (isPhasing(cart)) {
            double floor = cart.getEntityBoundingBox().minY + 0.01;
            event.getCollisionBoxesList().removeIf(box -> box.maxY > floor);
        }
    }

    /** Nobody on board suffocates on the way through. */
    @SubscribeEvent
    public static void protectPassengers(LivingAttackEvent event) {
        if (event.getSource() == DamageSource.IN_WALL && isPhasing(event.getEntity().getRidingEntity())) {
            event.setCanceled(true);
        }
    }

    private TrainPhasing() {}
}
