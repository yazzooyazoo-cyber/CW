package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModSounds;
import com.yazzooyazoo.cwflash.blur.BlurControl;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import lucraft.mods.lucraftcore.superpowers.SuperpowerHandler;
import lucraft.mods.lucraftcore.superpowers.abilities.Ability;
import lucraft.mods.lucraftcore.superpowers.events.AbilityKeyEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The exact opposite of someone's frequency. Anyone with a power can't use it for a few seconds, which stops even a
 * running speedster. Anything without a power is only dazed.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public class AbilityDiscord extends ResonanceAbility {
    private static final double RANGE = 24;
    private static final int XP = 12;

    /** Who is out of tune, and the world time when that ends. */
    private static final Map<EntityLivingBase, Long> OUT_OF_TUNE = new WeakHashMap<>();

    public AbilityDiscord(EntityLivingBase entity) {
        super(entity, 6);
    }

    @Override
    boolean use(EntityPlayerMP player) {
        EntityLivingBase target = Targeting.lookedAt(player, RANGE);
        if (target == null || !Targeting.mayHurt(player, target)) {
            Resonance.tell(player, "discord.no_target");
            return false;
        }
        int ticks = 80 + Resonance.level(player) * 8;
        boolean powered = SuperpowerHandler.hasSuperpower(target);
        if (powered) {
            putOutOfTune(target, ticks);
        }
        target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, ticks, powered ? 1 : 3));
        target.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, ticks, 0));
        if (target instanceof EntityPlayer) {
            target.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, ticks, 0));
            Resonance.tell((EntityPlayer) target, powered ? "discord.silenced" : "discord.dazed");
        }
        Resonance.tell(player, powered ? "discord.hit_powered" : "discord.hit", target.getDisplayName());
        ModNetwork.showDiscord(target, ticks);
        ModSounds.play(target, ModSounds.DISCORD, 1, 1);
        Resonance.practise(player, XP);
        return true;
    }

    public static void putOutOfTune(EntityLivingBase target, int ticks) {
        OUT_OF_TUNE.put(target, target.world.getTotalWorldTime() + ticks);
        silence(target);
    }

    public static boolean isOutOfTune(EntityLivingBase entity) {
        Long until = OUT_OF_TUNE.get(entity);
        return until != null && entity.world.getTotalWorldTime() < until;
    }

    private static void silence(EntityLivingBase target) {
        for (Ability ability : Ability.getAbilities(target)) {
            if (ability.getAbilityType() != Ability.AbilityType.CONSTANT && ability.isEnabled()) {
                ability.setEnabled(false);
            }
        }
        if (target instanceof EntityPlayerMP) {
            BlurControl.stop((EntityPlayerMP) target);
        }
    }

    @SubscribeEvent
    public static void keepSilent(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase living = event.getEntityLiving();
        if (OUT_OF_TUNE.isEmpty() || living.world.isRemote || !OUT_OF_TUNE.containsKey(living)) {
            return;
        }
        if (isOutOfTune(living)) {
            silence(living);
        } else {
            OUT_OF_TUNE.remove(living);
        }
    }

    /** Pressing an ability's key does nothing while out of tune. */
    @SubscribeEvent
    public static void blockKeys(AbilityKeyEvent.Server event) {
        if (isOutOfTune(event.entity)) {
            event.setCanceled(true);
        }
    }

    public static void forgetEverything() {
        OUT_OF_TUNE.clear();
    }
}
