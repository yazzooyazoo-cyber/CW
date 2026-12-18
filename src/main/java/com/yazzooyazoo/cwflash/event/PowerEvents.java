package com.yazzooyazoo.cwflash.event;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.command.CWFlashCommand;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.PlayerPowerProvider;
import com.yazzooyazoo.cwflash.power.Power;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps player powers attached, running, saved and in sync. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class PowerEvents {
    private static final int SYNC_INTERVAL_TICKS = 5;

    @SubscribeEvent
    public static void attachPower(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(CWFlash.id("player_power"), new PlayerPowerProvider());
        }
    }

    @SubscribeEvent
    public static void tickPower(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        PlayerPower.get(player).ifPresent(slot -> {
            Power power = slot.getPower();
            if (power == null) {
                return;
            }
            power.serverTick(player);
            if (power.isUrgent() || player.tickCount % SYNC_INTERVAL_TICKS == 0) {
                slot.syncIfChanged(player);
            }
        });
    }

    /** Minecraft makes a new player object after death or leaving the End, so the power is copied across. */
    @SubscribeEvent
    public static void copyPower(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Player original = event.getOriginal();
        original.reviveCaps();
        PlayerPower.get(original).ifPresent(oldSlot -> PlayerPower.get(player).ifPresent(newSlot -> {
            newSlot.deserializeNBT(oldSlot.serializeNBT());
            if (event.isWasDeath() && newSlot.getPower() != null) {
                newSlot.getPower().onRespawn(player);
            }
        }));
        original.invalidateCaps();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void interruptOnDeath(LivingDeathEvent event) {
        interrupt(event.getEntity());
    }

    /** Runs before the player is saved, so nothing half-finished ends up in the save. */
    @SubscribeEvent
    public static void interruptOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        interrupt(event.getEntity());
    }

    private static void interrupt(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            PlayerPower.find(player, Power.class).ifPresent(power -> power.onInterrupted(player));
        }
    }

    @SubscribeEvent
    public static void syncOnLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void syncOnRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void syncOnDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }

    /** When a player comes into view of another, tell the viewer about their power. */
    @SubscribeEvent
    public static void syncOnStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            ModNetwork.syncPowerTo(target, viewer);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        CWFlashCommand.register(event.getDispatcher());
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncPower(serverPlayer);
        }
    }

    private PowerEvents() {}
}
