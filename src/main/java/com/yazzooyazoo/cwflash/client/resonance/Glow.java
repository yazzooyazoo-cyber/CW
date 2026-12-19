package com.yazzooyazoo.cwflash.client.resonance;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

/** Drawing plain glowing shapes: rings, box outlines and labels. */
final class Glow {
    private static final int SEGMENTS = 48;
    private static final float FULL_BRIGHT = 240;
    private static final float LABEL_SHADE = 0.45F;

    /** Plain see-through colours with no texture or shading. Always followed by {@link #end}. */
    static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.003F);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_BRIGHT, FULL_BRIGHT);
    }

    static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    /**
     * A flat ring around the middle, facing along z, whose edge shakes like a plucked string.
     * The colours fade from the inside to the outside.
     */
    static void ring(float width, float height, float inner, float outer, int innerColor, float innerAlpha, int outerColor, float outerAlpha,
                     float shake, float time) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= SEGMENTS; i++) {
            float angle = (float) (Math.PI * 2 * i / SEGMENTS);
            float wave = 1 + shake * MathHelper.sin(angle * 8 + time * 0.9F) * MathHelper.cos(angle * 3 - time * 0.5F);
            float x = MathHelper.cos(angle) * wave * width;
            float y = MathHelper.sin(angle) * wave * height;
            vertex(buffer, x * inner, y * inner, innerColor, innerAlpha);
            vertex(buffer, x * outer, y * outer, outerColor, outerAlpha);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder buffer, float x, float y, int color, float alpha) {
        buffer.pos(x, y, 0).color(red(color), green(color), blue(color), alpha).endVertex();
    }

    static void boxOutline(AxisAlignedBB box, int color, float alpha, float lineWidth) {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.glLineWidth(lineWidth);
        RenderGlobal.drawSelectionBoundingBox(box, red(color), green(color), blue(color), alpha);
        GlStateManager.glLineWidth(1);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    /** A name at the current place that always turns to the player and can be read through walls. */
    static void label(String text, float size) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderManager camera = mc.getRenderManager();
        int half = mc.fontRenderer.getStringWidth(text) / 2;
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-camera.playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.gameSettings.thirdPersonView == 2 ? -camera.playerViewX : camera.playerViewX, 1, 0, 0);
        GlStateManager.scale(-size, -size, size);
        GlStateManager.disableDepth();
        begin();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        vertex(buffer, -half - 2, -2, 0, LABEL_SHADE);
        vertex(buffer, -half - 2, 9, 0, LABEL_SHADE);
        vertex(buffer, half + 2, 9, 0, LABEL_SHADE);
        vertex(buffer, half + 2, -2, 0, LABEL_SHADE);
        Tessellator.getInstance().draw();
        end();
        mc.fontRenderer.drawString(text, -half, 0, 0xFFFFFFFF);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    static float red(int color) {
        return (color >> 16 & 255) / 255F;
    }

    static float green(int color) {
        return (color >> 8 & 255) / 255F;
    }

    static float blue(int color) {
        return (color & 255) / 255F;
    }

    private Glow() {}
}
