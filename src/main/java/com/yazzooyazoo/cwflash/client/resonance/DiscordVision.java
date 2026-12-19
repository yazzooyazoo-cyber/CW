package com.yazzooyazoo.cwflash.client.resonance;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Broken rings jerking around someone whose power is out of tune. */
class DiscordVision extends Visions.Vision {
    private static final int RINGS = 3;

    private final int entityId;

    DiscordVision(int entityId, int ticks) {
        super(Math.max(1, ticks));
        this.entityId = entityId;
    }

    @Override
    void draw(float age, float partialTicks) {
        Entity entity = Minecraft.getMinecraft().world.getEntityByID(entityId);
        boolean isOwnBody = entity == Minecraft.getMinecraft().player && Minecraft.getMinecraft().gameSettings.thirdPersonView == 0;
        if (entity == null || isOwnBody) {
            return;
        }
        Visions.moveTo(new Vec3d(entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks,
                entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks + entity.height / 2,
                entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks));
        float size = entity.width / 2 + 0.6F;
        float alpha = 0.75F * Math.min(1, (lifetime - age) / 10);
        Glow.begin();
        for (int i = 0; i < RINGS; i++) {
            // Each ring stops and starts at its own beat instead of turning smoothly
            float turn = (int) (age / (2 + i)) * (47 + i * 31);
            GlStateManager.pushMatrix();
            GlStateManager.rotate(turn, 0.3F * i, 1, 0.5F);
            GlStateManager.rotate(90 + i * 40, 1, 0, 0);
            int color = i % 2 == 0 ? Visions.GOLD : Visions.VIOLET;
            Glow.ring(size, size, 0.9F, 1, color, 0, color, alpha, 0.22F, age * 3 + i * 5);
            GlStateManager.popMatrix();
        }
        Glow.end();
    }
}
