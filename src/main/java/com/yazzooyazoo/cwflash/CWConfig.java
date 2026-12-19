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

    @Config.Comment("Damage of a shockwave at power level 0. Each level adds 0.4.")
    @Config.RangeDouble(min = 0, max = 1000)
    public static double shockwaveDamage = 4;

    @Config.Comment("Whether shockwaves shatter glass.")
    public static boolean shockwaveBreaksGlass = true;

    @Config.Comment("Seconds until breaches close by themselves.")
    @Config.RangeInt(min = 5, max = 3600)
    public static int breachSeconds = 90;

    @Config.Comment("How far away a breach can be opened, in blocks.")
    @Config.RangeInt(min = 4, max = 128)
    public static int breachRange = 48;

    @Config.Comment("Whether two breaches can link different dimensions, such as the Overworld and the Nether.")
    public static boolean breachBetweenDimensions = true;
}
