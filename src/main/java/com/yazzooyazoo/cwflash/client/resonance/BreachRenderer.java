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
 * Draws a breach as ripples sinking into its middle, like the skin of a drum that was just hit. The middle is dark
 * until the breach leads somewhere, and then the other side can be seen.
 */
public class BreachRenderer extends Render<EntityBreach> {
    private static final int RIPPLES = 5;
    private static final float OPENING_TICKS = 8;
    private static final int DARK = 0x12061F;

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
        int rim = breach.isFirst() ? Visions.VIOLET : Visions.GOLD;
        int ripple = breach.isFirst() ? Visions.GOLD : Visions.VIOLET;
        float strength = breach.isLinked() ? 1 : 0.45F;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        BreachView.turnTo(facing);
        BreachView view = BreachView.of(breach);
        if (view != null) {
            view.draw(width, height, age, partialTicks, Math.sqrt(x * x + y * y + z * z));
            strength = 0.4F;
        }
        Glow.begin();
        GlStateManager.translate(0, 0, 0.004F);
        Glow.ring(width, height, 0, 0.95F, view == null ? DARK : rim, view == null ? 0.95F * strength : 0, rim, 0.45F, 0.04F, age);
        for (int i = 0; i < RIPPLES; i++) {
            float size = 1 - (age / 40 + (float) i / RIPPLES) % 1;
            float alpha = 0.8F * strength * Math.min(size, (1 - size) * 4);
            GlStateManager.translate(0, 0, 0.004F);
            Glow.ring(width, height, size * 0.88F, size * 0.94F, ripple, 0, ripple, alpha, 0.04F, age + i * 3);
            Glow.ring(width, height, size * 0.94F, size * 0.97F, ripple, alpha, ripple, 0, 0.04F, age + i * 3);
        }
        Glow.ring(width, height, 0.9F, 1, rim, 0.2F, 0xFFFFFF, 0.95F, 0.04F, age);
        Glow.ring(width, height, 1, 1.22F, rim, 0.8F, rim, 0, 0.04F, age);
        Glow.end();
        GlStateManager.popMatrix();
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(EntityBreach breach) {
        return null;
    }
}
