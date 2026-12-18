package com.yazzooyazoo.cwflash;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/** The mod's kinds of damage. Their settings are in {@code data/cwflash/damage_type}. */
public final class ModDamage {
    public static final ResourceKey<DamageType> PHASE_STRIKE =
            ResourceKey.create(Registries.DAMAGE_TYPE, CWFlash.id("phase_strike"));
    public static final ResourceKey<DamageType> SPEED_LIGHTNING =
            ResourceKey.create(Registries.DAMAGE_TYPE, CWFlash.id("speed_lightning"));

    public static DamageSource from(ServerPlayer attacker, ResourceKey<DamageType> type) {
        return new DamageSource(attacker.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), attacker);
    }

    private ModDamage() {}
}
