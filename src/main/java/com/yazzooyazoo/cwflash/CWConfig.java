package com.yazzooyazoo.cwflash;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Balance settings. Each world has its own copy in {@code serverconfig/cwflash-server.toml},
 * and servers send theirs to players automatically.
 */
public final class CWConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.DoubleValue SPEED_PER_GEAR;
    public static final ForgeConfigSpec.DoubleValue ENERGY_DRAIN_PER_GEAR;
    public static final ForgeConfigSpec.DoubleValue ENERGY_REGEN;
    public static final ForgeConfigSpec.DoubleValue XP_PER_BLOCK;
    public static final ForgeConfigSpec.DoubleValue PHASE_DRAIN;
    public static final ForgeConfigSpec.DoubleValue BLUR_DRAIN;
    public static final ForgeConfigSpec.DoubleValue PHASE_STRIKE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue LIGHTNING_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue LIGHTNING_MAKES_GLASS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("speedster");
        SPEED_PER_GEAR = builder
                .comment("Extra speed for each gear. 0.5 means +50% per gear.")
                .defineInRange("speedPerGear", 0.5, 0.0, 5.0);
        ENERGY_DRAIN_PER_GEAR = builder
                .comment("Energy used per second of running, multiplied by the current gear.")
                .defineInRange("energyDrainPerGear", 0.75, 0.0, 100.0);
        ENERGY_REGEN = builder
                .comment("Energy recovered per second while not running.")
                .defineInRange("energyRegen", 5.0, 0.0, 1000.0);
        XP_PER_BLOCK = builder
                .comment("Speedster XP earned for each block run with speed on.")
                .defineInRange("xpPerBlock", 1.0, 0.0, 1000.0);
        PHASE_DRAIN = builder
                .comment("Energy used per second of phasing.")
                .defineInRange("phaseDrain", 8.0, 0.0, 1000.0);
        BLUR_DRAIN = builder
                .comment("Energy used per second of blurring.")
                .defineInRange("blurDrain", 1.0, 0.0, 1000.0);
        PHASE_STRIKE_DAMAGE = builder
                .comment("Damage of a vibrating hand strike. It ignores armour.")
                .defineInRange("phaseStrikeDamage", 14.0, 0.0, 1000.0);
        LIGHTNING_DAMAGE = builder
                .comment("Damage of thrown lightning, before the bonus of 1 per gear.")
                .defineInRange("lightningDamage", 8.0, 0.0, 1000.0);
        LIGHTNING_MAKES_GLASS = builder
                .comment("Whether thrown lightning turns sand into glass.")
                .define("lightningMakesGlass", true);
        builder.pop();
        SPEC = builder.build();
    }

    private CWConfig() {}
}
