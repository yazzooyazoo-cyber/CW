package com.yazzooyazoo.cwflash;

import lucraft.mods.lucraftcore.superpowers.abilities.Ability;
import lucraft.mods.lucraftcore.superpowers.suitsets.SuitSet;
import lucraft.mods.speedsterheroes.abilities.AbilityPhasing;
import lucraft.mods.speedsterheroes.abilities.AbilitySuperSpeed;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/** Questions this addon asks Lucraft's mods. Everything that depends on how they work is in one place. */
public final class Speedsters {
    public static boolean isSpeedster(EntityLivingBase entity) {
        for (Ability ability : Ability.getAbilities(entity)) {
            if (ability instanceof AbilitySuperSpeed && ability.isUnlocked()) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPhasing(EntityLivingBase entity) {
        for (Ability ability : Ability.getAbilities(entity)) {
            if (ability instanceof AbilityPhasing && ability.isUnlocked() && ability.isEnabled()) {
                return true;
            }
        }
        return false;
    }

    /** Whether this is a piece of any suit made with Lucraft: Core. */
    public static boolean isSuitPiece(ItemStack stack) {
        return !stack.isEmpty() && SuitSet.getSuitSet(stack) != null;
    }

    private Speedsters() {}
}
