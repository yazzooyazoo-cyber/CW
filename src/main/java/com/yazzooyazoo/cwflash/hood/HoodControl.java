package com.yazzooyazoo.cwflash.hood;

import com.yazzooyazoo.cwflash.Speedsters;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;

/**
 * Takes a suit's mask off to show the player's face. The mask is tucked into the chestplate,
 * so it stays with the suit even if the suit goes into a ring or onto a stand.
 */
public final class HoodControl {
    private static final String HOOD_KEY = "CWFlashHood";

    public static void toggle(EntityPlayerMP player) {
        ItemStack mask = player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        ItemStack chest = player.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        if (!Speedsters.isSuitPiece(chest)) {
            tell(player, "message.cwflash.hood_no_suit");
            return;
        }

        NBTTagCompound tag = chest.getTagCompound();
        boolean isDown = tag != null && tag.hasKey(HOOD_KEY);
        if (isDown) {
            if (!mask.isEmpty()) {
                tell(player, "message.cwflash.hood_blocked");
                return;
            }
            player.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(tag.getCompoundTag(HOOD_KEY)));
            tag.removeTag(HOOD_KEY);
            if (tag.hasNoTags()) {
                chest.setTagCompound(null);
            }
        } else {
            if (!Speedsters.isSuitPiece(mask) || EnchantmentHelper.hasBindingCurse(mask)) {
                tell(player, "message.cwflash.hood_no_suit");
                return;
            }
            chest.setTagInfo(HOOD_KEY, mask.writeToNBT(new NBTTagCompound()));
            player.setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY);
        }
        player.world.playSound(null, player.getPosition(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, SoundCategory.PLAYERS, 0.7F, 1.3F);
    }

    private static void tell(EntityPlayerMP player, String message) {
        player.sendStatusMessage(new TextComponentTranslation(message), true);
    }

    private HoodControl() {}
}
