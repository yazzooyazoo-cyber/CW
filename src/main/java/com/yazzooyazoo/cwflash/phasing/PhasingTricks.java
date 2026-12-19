package com.yazzooyazoo.cwflash.phasing;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.Speedsters;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * New things to do while using SpeedsterHeroes' phasing:
 * shaking off anything stuck to you, reaching through walls, and striking with a vibrating hand.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class PhasingTricks {
    private static final double REACH_STEP = 0.25;

    private static final Set<EntityPlayer> WAS_PHASING = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<EntityPlayer, Long> NEXT_STRIKE = new WeakHashMap<>();
    /** The player currently reaching through a wall, whose use of the block behind it is left alone. */
    private static EntityPlayer reaching;

    /** Fire and stuck arrows are left behind when phasing starts. */
    @SubscribeEvent
    public static void shakeOff(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote) {
            return;
        }
        if (!Speedsters.isPhasing(player)) {
            WAS_PHASING.remove(player);
        } else if (WAS_PHASING.add(player)) {
            player.extinguish();
            player.setArrowCountInEntity(0);
        }
    }

    /** A bare-handed hit while phasing goes straight through armour. */
    @SubscribeEvent
    public static void strike(AttackEntityEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        Entity target = event.getTarget();
        if (!(target instanceof EntityLivingBase) || !player.getHeldItemMainhand().isEmpty() || !Speedsters.isPhasing(player)) {
            return;
        }
        event.setCanceled(true);
        long time = player.world.getTotalWorldTime();
        if (player.world.isRemote || time < NEXT_STRIKE.getOrDefault(player, 0L)) {
            return;
        }
        DamageSource source = new EntityDamageSource("cwflash.phase_strike", player).setDamageBypassesArmor();
        if (target.attackEntityFrom(source, (float) CWConfig.phaseStrikeDamage)) {
            NEXT_STRIKE.put(player, time + (long) (CWConfig.phaseStrikeCooldown * 20));
            player.world.playSound(null, target.getPosition(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.0F, 0.6F);
        }
    }

    /** Right clicking with an empty hand while phasing uses the first thing behind the wall. */
    @SubscribeEvent
    public static void reachThroughWalls(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (event.getHand() != EnumHand.MAIN_HAND || !player.getHeldItemMainhand().isEmpty()
                || player == reaching || !Speedsters.isPhasing(player)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (player instanceof EntityPlayerMP && event.getHitVec() != null) {
            reaching = player;
            try {
                reachThrough((EntityPlayerMP) player, event);
            } finally {
                reaching = null;
            }
        }
    }

    /** Goes through Minecraft's normal "use block" code so that protected areas stay protected. */
    private static void reachThrough(EntityPlayerMP player, PlayerInteractEvent.RightClickBlock clicked) {
        Vec3d eyes = player.getPositionEyes(1);
        Vec3d step = player.getLookVec().scale(REACH_STEP);
        double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue();
        Vec3d point = clicked.getHitVec();
        BlockPos pos = clicked.getPos();

        while (true) {
            IBlockState state = player.world.getBlockState(pos);
            if (!state.getBlock().isAir(state, player.world, pos) && player.interactionManager.processRightClickBlock(player, player.world,
                    player.getHeldItemMainhand(), EnumHand.MAIN_HAND, pos, clicked.getFace(),
                    (float) (point.x - pos.getX()), (float) (point.y - pos.getY()), (float) (point.z - pos.getZ())) == EnumActionResult.SUCCESS) {
                return;
            }
            BlockPos previous = pos;
            while (pos.equals(previous)) {
                point = point.add(step);
                pos = new BlockPos(point);
            }
            if (point.distanceTo(eyes) > reach) {
                return;
            }
        }
    }

    private PhasingTricks() {}
}
