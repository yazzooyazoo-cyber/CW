package com.yazzooyazoo.cwflash.client.resonance;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;

/**
 * A pair of small goggles over the eyes, with round lenses and a thin strap around the head. Everything is built at
 * half of Minecraft's usual size, so that the parts can be smaller than one pixel of a skin.
 */
public class EchoGogglesModel extends ModelBiped {
    public static final EchoGogglesModel INSTANCE = new EchoGogglesModel();

    private static final float DETAIL = 0.5F;
    /** The height of the middle of the eyes. */
    private static final int EYES = -7;

    private final ModelRenderer goggles = new ModelRenderer(this, 0, 0);

    private EchoGogglesModel() {
        super(0, 0, 64, 32);
        lens(-7);
        lens(1);
        // Bridge over the nose
        box(0, 8, -1, EYES - 1, -9.6F, 2, 1, 1);
        // Strap: from the lenses, along both sides and around the back
        box(0, 12, 6.3F, EYES - 1, -9.3F, 3, 2, 1);
        box(0, 12, -9.3F, EYES - 1, -9.3F, 3, 2, 1);
        box(10, 8, 8.3F, EYES - 1, -9.2F, 1, 2, 18);
        box(10, 8, -9.3F, EYES - 1, -9.2F, 1, 2, 18);
        box(0, 29, -9, EYES - 1, 8.3F, 18, 2, 1);
        // Buckles
        box(0, 16, 8.6F, EYES - 1.5F, -3, 1, 3, 2);
        box(0, 16, -9.6F, EYES - 1.5F, -3, 1, 3, 2);
    }

    /** A round rim with its corners left out, and glass a little deeper inside. */
    private void lens(int left) {
        int top = EYES - 3;
        box(0, 0, left + 1, top, -10.1F, 4, 1, 2);
        box(0, 0, left + 1, top + 5, -10.1F, 4, 1, 2);
        box(13, 0, left, top + 1, -10.1F, 1, 4, 2);
        box(13, 0, left + 5, top + 1, -10.1F, 1, 4, 2);
        box(20, 0, left + 1, top + 1, -9.6F, 4, 4, 1);
    }

    private void box(int textureX, int textureY, float x, float y, float z, int width, int height, int depth) {
        goggles.setTextureOffset(textureX, textureY).addBox(x, y, z, width, height, depth);
    }

    @Override
    public void render(Entity wearer, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, yaw, pitch, scale, wearer);
        GlStateManager.pushMatrix();
        if (isChild) {
            GlStateManager.scale(0.75F, 0.75F, 0.75F);
            GlStateManager.translate(0, 16 * scale, 0);
        } else if (wearer.isSneaking()) {
            GlStateManager.translate(0, 0.2F, 0);
        }
        bipedHead.postRender(scale);
        goggles.render(scale * DETAIL);
        GlStateManager.popMatrix();
    }
}
