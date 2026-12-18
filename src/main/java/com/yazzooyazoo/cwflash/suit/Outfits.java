package com.yazzooyazoo.cwflash.suit;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;

/** An outfit is four armour items, boots first, as kept by suit rings and suit stands. */
public final class Outfits {
    public static final List<EquipmentSlot> SLOTS =
            List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);

    public static NonNullList<ItemStack> empty() {
        return NonNullList.withSize(SLOTS.size(), ItemStack.EMPTY);
    }

    public static boolean hasSuit(List<ItemStack> outfit) {
        return outfit.stream().anyMatch(SuitArmorItem::isSuit);
    }

    public static boolean isWearingSuit(Player player) {
        return SLOTS.stream().anyMatch(slot -> SuitArmorItem.isSuit(player.getItemBySlot(slot)));
    }

    /**
     * Swaps suit pieces between a player and a stored outfit, changing the stored outfit in place.
     * Ordinary armour that was in the way is stored, and goes back on when the suit comes off.
     *
     * @return whether anything moved
     */
    public static boolean exchange(Player player, List<ItemStack> stored) {
        boolean changed = false;
        for (int i = 0; i < SLOTS.size(); i++) {
            EquipmentSlot slot = SLOTS.get(i);
            ItemStack worn = player.getItemBySlot(slot);
            ItemStack kept = stored.get(i);

            boolean involvesSuit = SuitArmorItem.isSuit(worn) || SuitArmorItem.isSuit(kept);
            boolean givesArmorBack = worn.isEmpty() && !kept.isEmpty();
            if (!involvesSuit && !givesArmorBack || EnchantmentHelper.hasBindingCurse(worn)) {
                continue;
            }
            stored.set(i, worn);
            player.setItemSlot(slot, kept);
            changed = true;
        }
        return changed;
    }

    private Outfits() {}
}
