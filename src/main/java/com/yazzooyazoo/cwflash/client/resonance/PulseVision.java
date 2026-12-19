package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.network.PulseMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Outlines around everything a pulse felt, drawn over walls. They appear from near to far as the pulse spreads. */
class PulseVision extends Visions.Vision {
    private static final int LIFETIME = 10 * 20;
    private static final float FADE_TICKS = 20;
    private static final float BLOCKS_PER_TICK = 3;
    private static final float LABEL_SIZE = 0.04F;

    private final PulseMessage felt;

    PulseVision(PulseMessage felt) {
        super(LIFETIME);
        this.felt = felt;
    }

    @Override
    void draw(float age, float partialTicks) {
        GlStateManager.disableDepth();
        for (int id : felt.living) {
            drawEntity(id, Visions.GOLD, false, age, partialTicks);
        }
        for (int id : felt.powered) {
            drawEntity(id, Visions.VIOLET, true, age, partialTicks);
        }
        for (Vec3d breach : felt.breaches) {
            drawBox(breach, new AxisAlignedBB(-0.8, -0.8, -0.8, 0.8, 0.8, 0.8), BreachRim.LIGHT_BLUE, age);
        }
        GlStateManager.enableDepth();
    }

    private void drawEntity(int id, int color, boolean named, float age, float partialTicks) {
        Entity entity = Minecraft.getMinecraft().world.getEntityByID(id);
        if (entity == null || entity.isDead) {
            return;
        }
        Vec3d feet = new Vec3d(entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks,
                entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks,
                entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks);
        double half = entity.width / 2;
        boolean shown = drawBox(feet, new AxisAlignedBB(-half, 0, -half, half, entity.height, half), color, age);
        if (shown && named) {
            GlStateManager.pushMatrix();
            Visions.moveTo(feet);
            GlStateManager.translate(0, entity.height + 0.6F, 0);
            Glow.label(entity.getName(), LABEL_SIZE);
            GlStateManager.popMatrix();
            GlStateManager.disableDepth();
        }
    }

    private boolean drawBox(Vec3d place, AxisAlignedBB box, int color, float age) {
        float since = age - (float) place.distanceTo(Minecraft.getMinecraft().player.getPositionVector()) / BLOCKS_PER_TICK;
        if (since < 0) {
            return false;
        }
        // Outlines beat twice a second, and flash when the pulse first reaches them
        float alpha = MathHelper.clamp((LIFETIME - age) / FADE_TICKS, 0, 1) * (0.7F + 0.3F * MathHelper.sin(since * 0.63F));
        float flash = Math.max(0, 1 - since / 6);
        GlStateManager.pushMatrix();
        Visions.moveTo(place);
        Glow.begin();
        Glow.boxOutline(box.grow(0.05 + flash * 0.5), color, alpha, 2 + flash * 3);
        Glow.end();
        GlStateManager.popMatrix();
        return true;
    }
}
