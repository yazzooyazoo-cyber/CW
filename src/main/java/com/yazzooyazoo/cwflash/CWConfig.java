package com.yazzooyazoo.cwflash;

import net.minecraftforge.common.config.Config;

/** Balance settings, saved in {@code config/cwflash.cfg}. */
@Config(modid = CWFlash.MOD_ID)
public class CWConfig {
    @Config.Comment("Damage of a phase strike, a bare-handed hit while phasing. It ignores armour.")
    @Config.RangeDouble(min = 0, max = 1000)
    public static double phaseStrikeDamage = 14;

    @Config.Comment("Seconds between phase strikes.")
    @Config.RangeDouble(min = 0, max = 600)
    public static double phaseStrikeCooldown = 2;

    @Config.Comment("The most minecarts that can phase together as one train.")
    @Config.RangeInt(min = 1, max = 64)
    public static int longestTrain = 16;

    @Config.Comment("Whether thrown lightning turns sand into glass.")
    public static boolean lightningMakesGlass = true;
}
