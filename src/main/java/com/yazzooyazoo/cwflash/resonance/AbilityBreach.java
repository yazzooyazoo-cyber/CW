package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.resonance.breach.Breaches;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;

/** Opens two breaches that lead to each other. See {@link Breaches#use} for where they open. */
public class AbilityBreach extends ResonanceAbility {
    private static final int XP = 10;

    public AbilityBreach(EntityLivingBase entity) {
        super(entity, 3);
    }

    @Override
    boolean use(EntityPlayerMP player) {
        if (!Breaches.use(player)) {
            return false;
        }
        if (Breaches.of(player).size() == 2) {
            Resonance.practise(player, XP);
        }
        return true;
    }
}
