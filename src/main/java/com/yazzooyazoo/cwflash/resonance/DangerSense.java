package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** A sudden flash when something outside the player's view decides to attack them. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class DangerSense {
    private static final double RANGE = 24;
    private static final double EDGE_OF_VIEW = Math.cos(Math.toRadians(50));
    private static final int TICKS_BETWEEN = 100;

    private static final Map<EntityPlayer, Long> NEXT_FLASH = new WeakHashMap<>();

    @SubscribeEvent
    public static void sense(LivingSetAttackTargetEvent event) {
        EntityLivingBase attacker = event.getEntityLiving();
        if (attacker.world.isRemote || !(event.getTarget() instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getTarget();
        long time = player.world.getTotalWorldTime();
        Vec3d way = attacker.getPositionVector().subtract(player.getPositionVector());
        if (Resonance.has(player) && time >= NEXT_FLASH.getOrDefault(player, 0L) && way.lengthVector() <= RANGE
                && way.normalize().dotProduct(player.getLookVec()) < EDGE_OF_VIEW) {
            NEXT_FLASH.put(player, time + TICKS_BETWEEN);
            ModNetwork.showDanger(player, attacker);
        }
    }

    private DangerSense() {}
}
