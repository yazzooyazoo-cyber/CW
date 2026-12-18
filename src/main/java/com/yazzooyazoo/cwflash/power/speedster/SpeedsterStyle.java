package com.yazzooyazoo.cwflash.power.speedster;

import net.minecraft.nbt.CompoundTag;

/**
 * How a speedster's lightning and phasing look. Players change it on the customise screen,
 * and it is saved with them and shown to everyone. Setters keep every value in range.
 */
public class SpeedsterStyle {
    public static final int MAX_BOLTS = 6;
    public static final int MIN_TRAIL = 4;
    public static final int MAX_TRAIL = 60;
    public static final double MIN_THICKNESS = 0.25;
    public static final double MAX_THICKNESS = 2;
    public static final int MAX_AFTERIMAGES = 4;

    /** Lightning colours to start from. */
    public enum Preset {
        FLASH("flash", 0xFFB300, 0xFFF6C8),
        REVERSE_FLASH("reverse_flash", 0xFF1E1E, 0xFFD2C8),
        ZOOM("zoom", 0x2F7BFF, 0xDCEBFF),
        SAVITAR("savitar", 0xC8D6FF, 0xFFFFFF),
        XS("xs", 0xA03CFF, 0xFFE9A0);

        public final String id;
        public final int color;
        public final int coreColor;

        Preset(String id, int color, int coreColor) {
            this.id = id;
            this.color = color;
            this.coreColor = coreColor;
        }
    }

    private int color = Preset.FLASH.color;
    private int coreColor = Preset.FLASH.coreColor;
    private int bolts = 3;
    private int trailTicks = 16;
    private double thickness = 1;
    private double jaggedness = 0.5;
    private double vibration = 0.5;
    private int afterimages = 2;
    private boolean sparks = true;

    public SpeedsterStyle copy() {
        CompoundTag tag = new CompoundTag();
        save(tag);
        SpeedsterStyle copy = new SpeedsterStyle();
        copy.load(tag);
        return copy;
    }

    public void save(CompoundTag tag) {
        tag.putInt("Color", color);
        tag.putInt("CoreColor", coreColor);
        tag.putInt("Bolts", bolts);
        tag.putInt("TrailTicks", trailTicks);
        tag.putDouble("Thickness", thickness);
        tag.putDouble("Jaggedness", jaggedness);
        tag.putDouble("Vibration", vibration);
        tag.putInt("Afterimages", afterimages);
        tag.putBoolean("Sparks", sparks);
    }

    /** Reads what {@link #save} wrote. An empty tag, such as from an older save, changes nothing. */
    public void load(CompoundTag tag) {
        if (!tag.contains("Color")) {
            return;
        }
        setColor(tag.getInt("Color"));
        setCoreColor(tag.getInt("CoreColor"));
        setBolts(tag.getInt("Bolts"));
        setTrailTicks(tag.getInt("TrailTicks"));
        setThickness(tag.getDouble("Thickness"));
        setJaggedness(tag.getDouble("Jaggedness"));
        setVibration(tag.getDouble("Vibration"));
        setAfterimages(tag.getInt("Afterimages"));
        setSparks(tag.getBoolean("Sparks"));
    }

    public void apply(Preset preset) {
        color = preset.color;
        coreColor = preset.coreColor;
    }

    /** The glow around each bolt, as 0xRRGGBB. */
    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color & 0xFFFFFF;
    }

    /** The bright middle of each bolt, as 0xRRGGBB. */
    public int getCoreColor() {
        return coreColor;
    }

    public void setCoreColor(int coreColor) {
        this.coreColor = coreColor & 0xFFFFFF;
    }

    /** How many bolts run side by side in the trail. */
    public int getBolts() {
        return bolts;
    }

    public void setBolts(int bolts) {
        this.bolts = (int) clamp(bolts, 1, MAX_BOLTS);
    }

    /** How long the trail lasts. 20 ticks is one second. */
    public int getTrailTicks() {
        return trailTicks;
    }

    public void setTrailTicks(int trailTicks) {
        this.trailTicks = (int) clamp(trailTicks, MIN_TRAIL, MAX_TRAIL);
    }

    public double getThickness() {
        return thickness;
    }

    public void setThickness(double thickness) {
        this.thickness = clamp(thickness, MIN_THICKNESS, MAX_THICKNESS);
    }

    /** From 0 for smooth streaks to 1 for wild bolts. */
    public double getJaggedness() {
        return jaggedness;
    }

    public void setJaggedness(double jaggedness) {
        this.jaggedness = clamp(jaggedness, 0, 1);
    }

    /** From 0 to 1, how far the body shakes while phasing or blurring. */
    public double getVibration() {
        return vibration;
    }

    public void setVibration(double vibration) {
        this.vibration = clamp(vibration, 0, 1);
    }

    /** How many shaking copies of the body appear while phasing or blurring. */
    public int getAfterimages() {
        return afterimages;
    }

    public void setAfterimages(int afterimages) {
        this.afterimages = (int) clamp(afterimages, 0, MAX_AFTERIMAGES);
    }

    /** Whether small arcs crackle over the body. */
    public boolean hasSparks() {
        return sparks;
    }

    public void setSparks(boolean sparks) {
        this.sparks = sparks;
    }

    private static double clamp(double value, double min, double max) {
        return Double.isNaN(value) ? min : Math.max(min, Math.min(max, value));
    }
}
