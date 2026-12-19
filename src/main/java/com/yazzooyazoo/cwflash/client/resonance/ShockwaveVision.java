package com.yazzooyazoo.cwflash.client.resonance;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.Vec3d;

/** Rings that race away from the player's hands and get wider. */
class ShockwaveVision extends Visions.Vision {
    private static final int RINGS = 4;
    private static final float TICKS_BETWEEN_RINGS = 1.5F;
    private static final float TRAVEL_TICKS = 7;

    private final Vec3d start;
    private final float yaw;
    private final float pitch;
    private final float range;

    ShockwaveVision(Vec3d start, float yaw, float pitch, float range) {
        super((int) (TRAVEL_TICKS + RINGS * TICKS_BETWEEN_RINGS) + 1);
        this.start = start;
        this.yaw = yaw;
        this.pitch = pitch;
        this.range = range;
    }

    @Override
    void draw(float age, float partialTicks) {
        Visions.moveTo(start);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.rotate(pitch, 1, 0, 0);
        Glow.begin();
        for (int i = 0; i < RINGS; i++) {
            float progress = (age - i * TICKS_BETWEEN_RINGS) / TRAVEL_TICKS;
            if (progress <= 0 || progress >= 1) {
                continue;
            }
            float size = 0.3F + progress * range * 0.5F;
            float alpha = 0.6F * (1 - progress);
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 0.5F + progress * range * 0.9F);
            Glow.ring(size, size, 0.72F, 0.9F, Visions.VIOLET, 0, Visions.VIOLET, alpha, 0.05F, age * 2);
            Glow.ring(size, size, 0.9F, 1, Visions.GOLD, alpha, Visions.GOLD, 0, 0.05F, age * 2);
            GlStateManager.popMatrix();
        }
        Glow.end();
    }
}
