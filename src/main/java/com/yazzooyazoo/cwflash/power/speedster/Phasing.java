package com.yazzooyazoo.cwflash.power.speedster;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Vibrating through solid matter. This is the server side of it. The movement itself is in
 * {@link com.yazzooyazoo.cwflash.event.SpeedsterEvents}, because the player's own game has to do it too.
 *
 * <p>Uses taken from the show:
 * <ul>
 * <li>Going through walls, and leaving behind anything stuck to you ("Tricksters")</li>
 * <li>Taking a whole train through an obstacle ("Untouchable")</li>
 * <li>Putting a hand through glass ("The Elongated Knight Rises")</li>
 * <li>The Reverse-Flash's vibrating hand</li>
 * </ul>
 */
public class Phasing {
    /** Blocks that cannot be phased through. Change the list in {@code data/cwflash/tags/blocks/phase_proof.json}. */
    public static final TagKey<Block> PHASE_PROOF = TagKey.create(Registries.BLOCK, CWFlash.id("phase_proof"));

    private static final double START_COST = 10;
    private static final double DODGE_COST = 4;
    private static final double REACH_COST = 5;
    private static final double STRIKE_COST = 25;
    private static final long STRIKE_COOLDOWN_TICKS = 40;
    private static final float THROWN_OUT_DAMAGE = 4;
    private static final int MAX_CARTS = 16;
    private static final double CART_LINK_DISTANCE = 1.5;

    private final SpeedsterPower power;
    private final SpeedsterStats stats;

    private boolean engaged;
    private boolean stopWhenClear;
    private boolean reaching;
    private long nextStrikeTime;
    @Nullable
    private Vec3 lastPosition;
    @Nullable
    private Vec3 lastClearPosition;
    @Nullable
    private ResourceKey<Level> dimension;
    /** Minecarts being phased, and whether each had gravity turned off beforehand. */
    private final Map<AbstractMinecart, Boolean> carts = new HashMap<>();

    Phasing(SpeedsterPower power) {
        this.power = power;
        this.stats = power.getStats();
    }

    void toggle(ServerPlayer player) {
        if (engaged) {
            if (isInsideBlocks(player)) {
                stopWhenClear = true;
                SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.phase_waiting"));
            } else {
                stop(player);
                SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.phase_off"));
            }
            return;
        }
        if (!power.checkUnlocked(player, "phase", SpeedsterStats.PHASE_LEVEL)) {
            return;
        }
        if (player.getVehicle() != null && !canPhaseVehicle(player)) {
            return;
        }
        if (stats.getEnergy() <= START_COST) {
            SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.low_energy"));
            return;
        }
        start(player);
    }

    private void start(ServerPlayer player) {
        engaged = true;
        stopWhenClear = false;
        lastPosition = player.position();
        lastClearPosition = isInsideBlocks(player) ? null : player.position();
        dimension = player.level().dimension();
        stats.setPhasing(true);
        stats.drainEnergy(START_COST);
        power.markUrgent();

        shakeOff(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.4F, 2.0F);
        SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.phase_on"));
    }

    /** Anything stuck to the player is left behind. */
    private static void shakeOff(ServerPlayer player) {
        player.clearFire();
        player.setTicksFrozen(0);
        player.setArrowCount(0);
        player.setStingerCount(0);
    }

    void tick(ServerPlayer player) {
        if (!engaged) {
            if (stats.isPhasing()) {
                stats.setPhasing(false);
                power.markUrgent();
            }
            return;
        }

        if (!player.level().dimension().equals(dimension)) {
            dimension = player.level().dimension();
            lastPosition = player.position();
            lastClearPosition = null;
        }
        if (touchesPhaseProof(player)) {
            throwOut(player, "message.cwflash.phase_blocked");
            return;
        }
        lastPosition = player.position();

        boolean inside = isInsideBlocks(player);
        if (!inside) {
            lastClearPosition = player.position();
            if (stopWhenClear) {
                stop(player);
                return;
            }
        }
        if (player.getVehicle() != null && !canPhaseVehicle(player)) {
            player.stopRiding();
        }
        updateCarts(player);

        stats.drainEnergy(CWConfig.PHASE_DRAIN.get() / SpeedsterPower.TICKS_PER_SECOND);
        power.markDirty();
        if (!stats.isPhasing()) {
            if (inside) {
                throwOut(player, "message.cwflash.thrown_out");
                player.hurt(player.damageSources().inWall(), THROWN_OUT_DAMAGE);
            } else {
                stop(player);
                SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.exhausted"));
            }
        }
    }

    /** Stops phasing right now, moving the player out of any blocks they are inside. */
    void interrupt(ServerPlayer player) {
        if (engaged) {
            if (isInsideBlocks(player)) {
                returnToClearPosition(player);
            }
            stop(player);
        }
    }

    private void throwOut(ServerPlayer player, String message) {
        returnToClearPosition(player);
        stop(player);
        SpeedsterPower.showStatus(player, Component.translatable(message));
    }

    private void returnToClearPosition(ServerPlayer player) {
        player.stopRiding();
        if (lastClearPosition != null) {
            player.teleportTo(lastClearPosition.x, lastClearPosition.y, lastClearPosition.z);
            player.resetFallDistance();
        }
    }

    private void stop(ServerPlayer player) {
        engaged = false;
        stopWhenClear = false;
        carts.forEach(Phasing::releaseCart);
        carts.clear();
        stats.setPhasing(false);
        power.markUrgent();
    }

    private static boolean isInsideBlocks(ServerPlayer player) {
        return !player.level().noCollision(player, player.getBoundingBox().deflate(0.01));
    }

    /** Checks the whole path since the last tick, so fast players cannot skip over a thin wall. */
    private boolean touchesPhaseProof(ServerPlayer player) {
        Vec3 position = player.position();
        Vec3 from = lastPosition == null ? position : lastPosition;
        Vec3 path = position.subtract(from);
        if (path.length() > SpeedsterPower.MAX_MOVE) {
            path = Vec3.ZERO; // A teleport, so there is nothing in between to check.
        }
        AABB box = player.getBoundingBox().deflate(0.01);
        int steps = Math.max(1, (int) Math.ceil(path.length() / 0.5));
        for (int i = 1; i <= steps; i++) {
            Vec3 back = path.scale((double) i / steps - 1);
            if (player.level().getBlockStates(box.move(back)).anyMatch(state -> state.is(PHASE_PROOF))) {
                return true;
            }
        }
        return false;
    }

    private boolean canPhaseVehicle(ServerPlayer player) {
        if (!(player.getVehicle() instanceof AbstractMinecart)) {
            SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.phase_mount"));
            return false;
        }
        return power.checkUnlocked(player, "train", SpeedsterStats.PHASE_CARTS_LEVEL);
    }

    /** Phases the player's minecart and every cart linked up behind or in front of it. */
    private void updateCarts(ServerPlayer player) {
        Set<AbstractMinecart> train = new HashSet<>();
        if (player.getVehicle() instanceof AbstractMinecart first) {
            Deque<AbstractMinecart> toCheck = new ArrayDeque<>();
            train.add(first);
            toCheck.add(first);
            while (!toCheck.isEmpty()) {
                AABB nearby = toCheck.remove().getBoundingBox().inflate(CART_LINK_DISTANCE);
                for (AbstractMinecart cart : player.level().getEntitiesOfClass(AbstractMinecart.class, nearby)) {
                    if (train.size() < MAX_CARTS && train.add(cart)) {
                        toCheck.add(cart);
                    }
                }
            }
        }

        carts.entrySet().removeIf(entry -> {
            if (train.contains(entry.getKey())) {
                return false;
            }
            releaseCart(entry.getKey(), entry.getValue());
            return true;
        });
        for (AbstractMinecart cart : train) {
            carts.putIfAbsent(cart, cart.isNoGravity());
            cart.noPhysics = true;
            // Where the rails are buried the carts glide straight on instead of dropping or grinding to a halt.
            cart.setNoGravity(true);
            cart.setOnGround(false);
        }
    }

    private static void releaseCart(AbstractMinecart cart, boolean hadNoGravity) {
        cart.noPhysics = false;
        cart.setNoGravity(hadNoGravity);
    }

    /** Called when something hits a phasing player and passes straight through. */
    public void onDodge() {
        stats.drainEnergy(DODGE_COST);
        power.markDirty();
    }

    /** Puts a vibrating hand through the target. Needs an empty hand and ignores armour. */
    public void strike(ServerPlayer player, Entity target) {
        if (!(target instanceof LivingEntity) || !power.checkUnlocked(player, "strike", SpeedsterStats.PHASE_STRIKE_LEVEL)) {
            return;
        }
        if (!player.getMainHandItem().isEmpty()) {
            SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.phase_weapon"));
            return;
        }
        long time = player.level().getGameTime();
        if (time < nextStrikeTime) {
            return;
        }
        if (stats.getEnergy() <= STRIKE_COST) {
            SpeedsterPower.showStatus(player, Component.translatable("message.cwflash.low_energy"));
            return;
        }
        nextStrikeTime = time + STRIKE_COOLDOWN_TICKS;
        if (target.hurt(ModDamage.from(player, ModDamage.PHASE_STRIKE), CWConfig.PHASE_STRIKE_DAMAGE.get().floatValue())) {
            stats.drainEnergy(STRIKE_COST);
            power.markUrgent();
            player.level().playSound(null, target.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
    }

    /** True while {@link #reachThrough} is using a block, so that use is left alone. */
    public boolean isReaching() {
        return reaching;
    }

    /**
     * Reaches through what the player clicked to use the first thing behind it, such as a chest or lever.
     * Goes through Minecraft's normal "use block" code so that protected areas stay protected.
     */
    public void reachThrough(ServerPlayer player, BlockHitResult clicked) {
        Vec3 step = player.getLookAngle().scale(0.25);
        Vec3 eye = player.getEyePosition();
        Vec3 point = clicked.getLocation().add(step.scale(0.1));
        BlockPos pos = clicked.getBlockPos();
        boolean behind = false;

        reaching = true;
        try {
            while (true) {
                BlockState state = player.level().getBlockState(pos);
                if (state.is(PHASE_PROOF)) {
                    return;
                }
                if (!state.isAir()) {
                    BlockHitResult hit = new BlockHitResult(point, clicked.getDirection(), pos, false);
                    if (player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit).consumesAction()) {
                        if (behind) {
                            stats.drainEnergy(REACH_COST);
                            power.markDirty();
                        }
                        return;
                    }
                }
                BlockPos previous = pos;
                while (pos.equals(previous)) {
                    point = point.add(step);
                    pos = BlockPos.containing(point);
                }
                if (point.distanceTo(eye) > player.getBlockReach()) {
                    return;
                }
                behind = true;
            }
        } finally {
            reaching = false;
        }
    }
}
