package com.yazzooyazoo.cwflash.power.speedster;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.ModDamage;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Throws the lightning built up by running, as Jay Garrick teaches Barry in "Flash of Two Worlds".
 * It damages and slows what it hits, and turns sand into glass like it did to the Sand Demon.
 */
final class LightningThrow {
    private static final double RANGE = 40;
    private static final int SLOW_TICKS = 40;

    static void fire(ServerPlayer player, int gear) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 reach = player.getLookAngle().scale(RANGE);

        BlockHitResult block = level.clip(new ClipContext(eye, eye.add(reach),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = block.getLocation();

        AABB searchArea = player.getBoundingBox().expandTowards(reach).inflate(1);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, player, eye, end, searchArea,
                target -> target instanceof LivingEntity && target.isAlive() && !target.isSpectator());
        if (entity != null) {
            end = entity.getEntity().getBoundingBox().getCenter();
            strike(player, entity.getEntity(), gear);
        } else if (block.getType() == HitResult.Type.BLOCK && CWConfig.LIGHTNING_MAKES_GLASS.get()) {
            meltSand(player, block.getBlockPos());
        }

        // Starts beside the player rather than in their face.
        Vec3 hand = eye.add(0, -0.4, 0).add(player.getLookAngle().scale(0.6));
        ModNetwork.showLightning(player, hand, end);
        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    private static void strike(ServerPlayer player, Entity target, int gear) {
        float damage = CWConfig.LIGHTNING_DAMAGE.get().floatValue() + gear;
        if (target.hurt(ModDamage.from(player, ModDamage.SPEED_LIGHTNING), damage) && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 3));
        }
    }

    private static void meltSand(ServerPlayer player, BlockPos center) {
        Level level = player.level();
        if (!player.mayBuild()) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            if ((state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)) && level.mayInteract(player, pos)) {
                level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
            }
        }
    }

    private LightningThrow() {}
}
