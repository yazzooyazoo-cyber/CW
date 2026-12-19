package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.resonance.breach.Breach;
import com.yazzooyazoo.cwflash.resonance.breach.EntityBreach;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Draws a breach as a hole with a thick rim of blue energy. The middle is dark until the breach leads somewhere, and
 * then the other side can be seen.
 */
public class BreachRenderer extends Render<EntityBreach> {
    private static final float OPENING_TICKS = 8;
    private static final int DARK = 0x030A24;
    /** Keeps the layers from flickering through each other. */
    private static final float LAYER_GAP = 0.004F;

    public BreachRenderer(RenderManager manager) {
        super(manager);
        shadowSize = 0;
    }

    @Override
    public void doRender(EntityBreach breach, double x, double y, double z, float yaw, float partialTicks) {
        float age = breach.ticksExisted + partialTicks;
        float open = Math.min(1, age / OPENING_TICKS);
        EnumFacing facing = breach.getFacing();
        boolean flat = facing.getAxis() == EnumFacing.Axis.Y;
        float width = (float) Breach.HALF_WIDTH * open;
        float height = (flat ? (float) Breach.HALF_WIDTH : (float) Breach.HALF_HEIGHT) * open;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        BreachView.turnTo(facing);
        BreachView view = BreachView.of(breach);
        if (view != null) {
            view.draw(width, height, age, partialTicks, Math.sqrt(x * x + y * y + z * z));
        }
        Glow.begin();
        GlStateManager.translate(0, 0, LAYER_GAP);
        if (view == null) {
            Glow.ring(width, height, 0, 1, DARK, 0.95F, BreachRim.BLUE, 0.8F, 0.04F, age);
        }
        GlStateManager.translate(0, 0, LAYER_GAP);
        BreachRim.drawSwirls(width, height, age, view == null ? 0.7F : 0.25F);
        GlStateManager.translate(0, 0, LAYER_GAP);
        BreachRim.draw(width, height, age);
        Glow.end();
        GlStateManager.popMatrix();
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(EntityBreach breach) {
        return null;
    }
}
