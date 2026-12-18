package com.yazzooyazoo.cwflash.suit;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** Moves suits in and out of rings, and hoods up and down. Server side. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class SuitControls {
    /** How long a suit takes to shrink into a ring or grow out of it. The client animation uses this too. */
    public static final int CHANGE_TICKS = 10;

    private static final int COOLDOWN_TICKS = 20;

    /** When each player may change again. */
    private static final Map<ServerPlayer, Long> READY_TIMES = new WeakHashMap<>();
    /** Players whose suit is shrinking, and when it will be fully inside the ring. */
    private static final Map<ServerPlayer, Long> STORING = new WeakHashMap<>();

    public static void perform(ServerPlayer player, SuitAction action) {
        switch (action) {
            case TOGGLE_SUIT -> toggleSuit(player);
            case TOGGLE_HOOD -> toggleHood(player);
        }
    }

    public static void toggleSuit(ServerPlayer player) {
        long time = player.level().getGameTime();
        if (time < READY_TIMES.getOrDefault(player, 0L)) {
            return;
        }
        boolean wearing = Outfits.isWearingSuit(player);
        ItemStack ring = findRing(player, !wearing);
        if (ring.isEmpty()) {
            player.displayClientMessage(Component.translatable(
                    wearing ? "message.cwflash.no_empty_ring" : "message.cwflash.no_suit_ring"), true);
            return;
        }

        READY_TIMES.put(player, time + COOLDOWN_TICKS);
        ModNetwork.showSuitChange(player, !wearing);
        if (wearing) {
            STORING.put(player, time + CHANGE_TICKS); // Keeps the suit on until it has finished shrinking.
        } else {
            exchangeWithRing(player, ring);
        }
        showEffects(player);
    }

    @SubscribeEvent
    public static void finishStoring(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Long doneTime = STORING.get(player);
        if (doneTime == null || player.level().getGameTime() < doneTime) {
            return;
        }
        STORING.remove(player);
        // Looked up again in case the ring was dropped or the suit taken off in the meantime.
        ItemStack ring = findRing(player, false);
        if (player.isAlive() && !ring.isEmpty() && Outfits.isWearingSuit(player)) {
            exchangeWithRing(player, ring);
        }
    }

    private static void exchangeWithRing(ServerPlayer player, ItemStack ring) {
        NonNullList<ItemStack> outfit = SuitRingItem.getOutfit(ring);
        Outfits.exchange(player, outfit);
        SuitRingItem.setOutfit(ring, outfit);
    }

    /** Finds a ring with or without a suit inside, trying the hands before the rest of the inventory. */
    private static ItemStack findRing(ServerPlayer player, boolean withSuit) {
        if (isRing(player.getMainHandItem(), withSuit)) {
            return player.getMainHandItem();
        }
        if (isRing(player.getOffhandItem(), withSuit)) {
            return player.getOffhandItem();
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (isRing(inventory.getItem(i), withSuit)) {
                return inventory.getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isRing(ItemStack stack, boolean withSuit) {
        return stack.getItem() instanceof SuitRingItem && Outfits.hasSuit(SuitRingItem.getOutfit(stack)) == withSuit;
    }

    private static void showEffects(ServerPlayer player) {
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY(0.5), player.getZ(), 25, 0.3, 0.5, 0.3, 0.1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    private static void toggleHood(ServerPlayer player) {
        ItemStack cowl = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!SuitArmorItem.isSuit(cowl)) {
            return;
        }
        SuitArmorItem.setHoodDown(cowl, !SuitArmorItem.isHoodDown(cowl));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.7F, 1.3F);
    }

    private SuitControls() {}
}
