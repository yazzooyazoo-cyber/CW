package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.network.PulseMessage;
import com.yazzooyazoo.cwflash.resonance.breach.Breach;
import com.yazzooyazoo.cwflash.resonance.breach.Breaches;
import lucraft.mods.lucraftcore.superpowers.SuperpowerHandler;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;

/**
 * Feels the vibration of everything alive nearby, through walls. Anyone with a power stands out and can be felt
 * from further away, even if they are invisible or blurring, and so can breaches.
 */
public class AbilityPulse extends ResonanceAbility {
    private static final int POWERED_RANGE = 64;
    private static final int BREACH_RANGE = 128;
    private static final int XP = 10;

    public AbilityPulse(EntityLivingBase entity) {
        super(entity, 2);
    }

    @Override
    boolean use(EntityPlayerMP player) {
        int range = 20 + 2 * Resonance.level(player);
        PulseMessage felt = new PulseMessage();
        for (EntityLivingBase living : player.world.getEntitiesWithinAABB(EntityLivingBase.class, player.getEntityBoundingBox().grow(POWERED_RANGE))) {
            boolean powered = SuperpowerHandler.hasSuperpower(living);
            if (living != player && living.isEntityAlive() && !(living instanceof EntityArmorStand)
                    && !(living instanceof EntityPlayerMP && ((EntityPlayerMP) living).isSpectator())
                    && living.getDistance(player) <= (powered ? POWERED_RANGE : range)) {
                felt.addLiving(living, powered);
            }
        }
        for (Breach breach : Breaches.in(player.world)) {
            if (breach.pos.distanceTo(player.getPositionVector()) <= BREACH_RANGE) {
                felt.addBreach(breach.pos);
            }
        }
        ModNetwork.showPulse(player, felt);
        player.world.playSound(null, player.getPosition(), SoundEvents.BLOCK_NOTE_BELL, SoundCategory.PLAYERS, 0.8F, 0.5F);
        Resonance.tell(player, felt.isEmpty() ? "pulse.nothing" : "pulse.felt", felt.size());
        if (!felt.isEmpty()) {
            Resonance.practise(player, XP);
        }
        return true;
    }
}
