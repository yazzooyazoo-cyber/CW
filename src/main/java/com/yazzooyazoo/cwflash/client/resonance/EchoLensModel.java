package com.yazzooyazoo.cwflash.client.resonance;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

/** A headband with one big lens in front and two tuning forks at the side. */
public class EchoLensModel extends ModelBiped {
    public static final EchoLensModel INSTANCE = new EchoLensModel();

    private EchoLensModel() {
        super(0, 0, 64, 32);
        bipedHead = new ModelRenderer(this, 0, 0);
        bipedHeadwear = new ModelRenderer(this, 0, 0);
        // Band
        box(0, 0, -5, -5, -5, 10, 2, 1);
        box(0, 0, -5, -5, 4, 10, 2, 1);
        box(0, 4, 4, -5, -4, 1, 2, 8);
        box(0, 4, -5, -5, -4, 1, 2, 8);
        // Lens: a gold rim with the crystal standing out of it
        box(24, 0, -4.5F, -6.5F, -6, 5, 5, 1);
        box(38, 0, -3.5F, -5.5F, -6.6F, 3, 3, 1);
        // Forks: two on one handle, so that they ring together
        box(0, 16, 5, -10, -2, 1, 4, 1);
        box(0, 16, 5, -10, 0, 1, 4, 1);
        box(6, 16, 5, -6, -2, 1, 1, 3);
        box(16, 16, 5, -5, -1, 1, 2, 1);
    }

    private void box(int textureX, int textureY, float x, float y, float z, int width, int height, int depth) {
        bipedHead.setTextureOffset(textureX, textureY).addBox(x, y, z, width, height, depth);
    }
}
