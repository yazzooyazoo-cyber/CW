package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.suit.SuitArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

/** Tells Minecraft to draw suits with {@link SuitModel} instead of the usual bulky armour. */
public class SuitArmorExtensions implements IClientItemExtensions {
    @Override
    @NotNull
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        return SuitModel.Set.get(slot, hasSlimArms(wearer))
                .prepare(slot, SuitArmorItem.isHoodDown(stack), SuitAnimations.getSize(wearer));
    }

    static boolean hasSlimArms(Entity wearer) {
        return wearer instanceof AbstractClientPlayer player && player.getModelName().equals("slim");
    }
}
