package com.yazzooyazoo.cwflash.event;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModDamage;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Optional;

/** How phasing changes the normal rules of the game. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class SpeedsterEvents {
    private static final double MAX_STEP = 1;

    private static Optional<SpeedsterPower> phasing(Entity entity) {
        return entity instanceof Player player
                ? PlayerPower.find(player, SpeedsterPower.class).filter(speedster -> speedster.getStats().isPhasing())
                : Optional.empty();
    }

    /**
     * Turns off collisions for a phasing player. Minecraft turns them back on every tick just before this runs,
     * so nothing has to be undone. It runs on both the server and the player's own game, which must agree.
     */
    @SubscribeEvent
    public static void moveThroughBlocks(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Player player && phasing(player).isPresent()) {
            player.noPhysics = true;
            if (player.isLocalPlayer() && !player.isPassenger() && !player.getAbilities().flying) {
                keepOnFloor(player);
            }
        }
    }

    /**
     * Without collisions the player would fall through the world, so floors and ceilings are checked by hand.
     * Minecraft's check ignores blocks the player is already inside, which is what lets walls through.
     */
    private static void keepOnFloor(Player player) {
        player.horizontalCollision = false;
        stepUp(player);
        Vec3 motion = player.getDeltaMovement();
        if (motion.y == 0) {
            return;
        }
        Vec3 allowed = Entity.collideBoundingBox(player, new Vec3(0, motion.y, 0),
                player.getBoundingBox(), player.level(), List.of());
        player.setDeltaMovement(motion.x, allowed.y, motion.z);

        boolean landed = motion.y < 0 && allowed.y > motion.y;
        player.setOnGround(landed);
        if (landed) {
            player.resetFallDistance();
        }
    }

    /**
     * Lets a phasing player walk up hills and stairs instead of sinking into them.
     * Anything taller than a block, like a wall, leaves no room to step up and is phased through.
     */
    private static void stepUp(Player player) {
        AABB box = player.getBoundingBox();
        AABB raised = box.move(0, MAX_STEP, 0);
        // Shrunk slightly so that only touching a block does not count as being inside it.
        if (player.level().noCollision(player, box.deflate(0.001))
                || !player.level().noCollision(player, raised.deflate(0.001))) {
            return;
        }
        double drop = Entity.collideBoundingBox(player, new Vec3(0, -MAX_STEP, 0), raised, player.level(), List.of()).y;
        player.setPos(player.getX(), player.getY() + MAX_STEP + drop, player.getZ());
    }

    /** Arrows and other projectiles carry on through a phasing player. */
    @SubscribeEvent
    public static void passThroughProjectiles(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && phasing(hit.getEntity()).isPresent()) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    @SubscribeEvent
    public static void passThroughHits(LivingAttackEvent event) {
        DamageSource source = event.getSource();

        // Passengers of a phasing train should not suffocate on the way through.
        if (source.is(DamageTypes.IN_WALL) && event.getEntity().getVehicle() instanceof AbstractMinecart cart && cart.noPhysics) {
            event.setCanceled(true);
            return;
        }

        // Another speedster's vibrating hand can still connect.
        boolean isHit = source.getDirectEntity() != null
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(ModDamage.PHASE_STRIKE);
        if (isHit && event.getEntity() instanceof ServerPlayer player) {
            phasing(player).ifPresent(speedster -> {
                event.setCanceled(true);
                speedster.getPhasing().onDodge();
            });
        }
    }

    /** A phasing player's normal attacks pass through, but a bare hand becomes a phase strike. */
    @SubscribeEvent
    public static void phaseStrike(AttackEntityEvent event) {
        phasing(event.getEntity()).ifPresent(speedster -> {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer player) {
                speedster.getPhasing().strike(player, event.getTarget());
            }
        });
    }

    /** Right clicking with an empty hand while phasing reaches through walls. */
    @SubscribeEvent
    public static void reachThroughWalls(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
            return;
        }
        phasing(player).filter(speedster -> !speedster.getPhasing().isReaching()).ifPresent(speedster -> {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (player instanceof ServerPlayer serverPlayer) {
                speedster.getPhasing().reachThrough(serverPlayer, event.getHitVec());
            }
        });
    }

    private SpeedsterEvents() {}
}
