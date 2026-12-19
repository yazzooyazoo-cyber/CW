package com.yazzooyazoo.cwflash.stand;

import com.yazzooyazoo.cwflash.Speedsters;
import lucraft.mods.speedsterheroes.items.ItemRing;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;

import java.util.List;

/** An outfit is four armour items, boots first. */
public final class Outfits {
    public static final EntityEquipmentSlot[] SLOTS = {
            EntityEquipmentSlot.FEET, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.HEAD};

    public static NonNullList<ItemStack> empty() {
        return NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    }

    /** Which place in an outfit this item belongs in, or -1 if it is not armour. */
    public static int placeFor(ItemStack stack) {
        EntityEquipmentSlot slot = EntityLiving.getSlotForItemStack(stack);
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Swaps suit pieces between a player and a stand, changing the stand's outfit in place.
     * Ordinary armour only moves if a suit piece needs its place.
     *
     * @return whether anything moved
     */
    public static boolean exchange(EntityPlayer player, List<ItemStack> stored) {
        boolean changed = false;
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack worn = player.getItemStackFromSlot(SLOTS[i]);
            ItemStack kept = stored.get(i);

            boolean involvesSuit = Speedsters.isSuitPiece(worn) || Speedsters.isSuitPiece(kept);
            boolean givesArmorBack = worn.isEmpty() && !kept.isEmpty();
            if (!involvesSuit && !givesArmorBack || EnchantmentHelper.hasBindingCurse(worn)) {
                continue;
            }
            stored.set(i, worn);
            player.setItemStackToSlot(SLOTS[i], kept);
            changed = true;
        }
        return changed;
    }

    public static boolean isRing(ItemStack stack) {
        return stack.getItem() instanceof ItemRing;
    }

    /** Takes the outfit out of one of SpeedsterHeroes' suit rings. The ring still holds it until it is refilled. */
    public static NonNullList<ItemStack> fromRing(ItemStack ring) {
        NonNullList<ItemStack> outfit = empty();
        ItemStack[] inside = ItemRing.getArmorInRing(ring);
        if (inside != null) {
            for (ItemStack piece : inside) {
                int place = piece == null || piece.isEmpty() ? -1 : placeFor(piece);
                if (place >= 0) {
                    outfit.set(place, piece.copy());
                }
            }
        }
        return outfit;
    }

    public static void intoRing(ItemStack ring, List<ItemStack> outfit) {
        if (outfit.stream().allMatch(ItemStack::isEmpty)) {
            // SpeedsterHeroes can only put a suit in, so emptying a ring means clearing what it wrote.
            NBTTagCompound tag = ring.getTagCompound();
            if (tag != null) {
                tag.removeTag("ItemInventory");
                tag.removeTag("SpeedsterType");
            }
            return;
        }
        ItemRing.setArmorIn(ring, outfit.get(3), outfit.get(2), outfit.get(1), outfit.get(0));
    }

    /** Suit rings can only hold suits, so ordinary armour has to stay where it is. */
    public static boolean fitsInRing(List<ItemStack> outfit) {
        for (ItemStack piece : outfit) {
            if (!piece.isEmpty() && !Speedsters.isSuitPiece(piece)) {
                return false;
            }
        }
        return true;
    }

    private Outfits() {}
}
