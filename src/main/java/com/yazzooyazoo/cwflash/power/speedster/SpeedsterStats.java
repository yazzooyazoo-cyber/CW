package com.yazzooyazoo.cwflash.power.speedster;

/**
 * The numbers behind a speedster and the rules for changing them.
 * This class has no Minecraft code in it, which keeps the balance easy to read and test.
 */
public class SpeedsterStats {
    public static final int MAX_LEVEL = 20;
    public static final int MAX_GEAR = 10;

    public static final int BLUR_LEVEL = 2;
    public static final int PHASE_LEVEL = 3;
    public static final int LIGHTNING_LEVEL = 5;
    public static final int PHASE_CARTS_LEVEL = 8;
    public static final int PHASE_STRIKE_LEVEL = 10;

    /** Blocks to run before there is enough charge to throw lightning. */
    public static final double BLOCKS_PER_CHARGE = 60;

    private int level = 1;
    private double xp;
    private double energy = maxEnergyAt(1);
    private int gear = 1;
    private double charge;
    private boolean active;
    private boolean phasing;
    private boolean blurring;

    /** Level 1 has 100 energy and each level adds 10. */
    public static double maxEnergyAt(int level) {
        return 100 + 10 * (level - 1);
    }

    /** XP needed to go from this level to the next. Level 1 needs 250. */
    public static double xpToNextLevel(int level) {
        return Math.floor(250 * Math.pow(level, 1.5));
    }

    /** A new gear unlocks every second level, with all of them open by level 18. */
    public static int maxGearAt(int level) {
        return Math.min(MAX_GEAR, 1 + level / 2);
    }

    /** Puts saved numbers back, correcting anything out of range. */
    public void restore(int level, double xp, double energy, int gear, double charge) {
        this.level = clamp(level, 1, MAX_LEVEL);
        this.xp = Math.max(0, xp);
        this.energy = Math.max(0, Math.min(energy, getMaxEnergy()));
        this.gear = clamp(gear, 1, getMaxGear());
        this.charge = Math.max(0, Math.min(charge, 1));
    }

    /** Sets the level directly, clearing progress towards the next one and refilling energy. */
    public void setLevel(int newLevel) {
        restore(newLevel, 0, maxEnergyAt(clamp(newLevel, 1, MAX_LEVEL)), gear, charge);
    }

    /** Adds XP and returns how many levels were gained. */
    public int addXp(double amount) {
        if (level >= MAX_LEVEL) {
            return 0;
        }
        int before = level;
        xp += amount;
        while (level < MAX_LEVEL && xp >= xpToNextLevel(level)) {
            xp -= xpToNextLevel(level);
            level++;
        }
        if (level >= MAX_LEVEL) {
            xp = 0;
        }
        return level - before;
    }

    /** Uses energy. Returns true if that used up the last of it, which also stops everything in use. */
    public boolean drainEnergy(double amount) {
        energy = Math.max(0, energy - amount);
        if (energy > 0) {
            return false;
        }
        stopAll();
        return true;
    }

    public void stopAll() {
        active = false;
        phasing = false;
        blurring = false;
    }

    /** Recovers energy and returns whether there was any room for it. */
    public boolean regenEnergy(double amount) {
        if (amount <= 0 || energy >= getMaxEnergy()) {
            return false;
        }
        energy = Math.min(getMaxEnergy(), energy + amount);
        return true;
    }

    public void refillEnergy() {
        energy = getMaxEnergy();
    }

    /** Running builds up the electricity used to throw lightning. */
    public void addCharge(double blocksRun) {
        charge = Math.min(1, charge + blocksRun / BLOCKS_PER_CHARGE);
    }

    /** Uses the whole charge if it is full, and returns whether it was. */
    public boolean spendCharge() {
        if (charge < 1) {
            return false;
        }
        charge = 0;
        return true;
    }

    /** Moves up or down by this many gears and returns whether the gear changed. */
    public boolean shiftGear(int change) {
        int newGear = clamp(gear + change, 1, getMaxGear());
        boolean changed = newGear != gear;
        gear = newGear;
        return changed;
    }

    public int getLevel() {
        return level;
    }

    public double getXp() {
        return xp;
    }

    public double getEnergy() {
        return energy;
    }

    public int getGear() {
        return gear;
    }

    /** From 0 to 1. Lightning can be thrown at 1. */
    public double getCharge() {
        return charge;
    }

    public double getMaxEnergy() {
        return maxEnergyAt(level);
    }

    public int getMaxGear() {
        return maxGearAt(level);
    }

    /** Whether super speed is on. */
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isPhasing() {
        return phasing;
    }

    public void setPhasing(boolean phasing) {
        this.phasing = phasing;
    }

    /** Whether the player is vibrating to hide who they are. */
    public boolean isBlurring() {
        return blurring;
    }

    public void setBlurring(boolean blurring) {
        this.blurring = blurring;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
