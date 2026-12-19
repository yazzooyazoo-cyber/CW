package com.yazzooyazoo.cwflash.client.resonance;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * The thick blue edge of a breach. It is made of bands that each follow their own waves around the opening, so they
 * keep crossing each other, with wisps of energy coming loose from the outside. Sizes are compared to the opening.
 */
final class BreachRim {
    static final int BLUE = 0x1A7DFF;
    static final int LIGHT_BLUE = 0x62C8FF;

    private static final int SEGMENTS = 96;
    private static final int WISPS = 11;
    private static final int WISP_STEPS = 10;
    private static final int WISP_COLOR = 0x8AD8FF;
    private static final float WISP_LENGTH = 0.75F;
    private static final int SWIRLS = 5;
    private static final float SWIRL_WIDTH = 0.05F;

    /** From the soft glow at the back to the bright threads in front. */
    private static final Band[] BANDS = {
            new Band(1.10F, 0.34F, 0x1246FF, 0.55F, new Wave(0.03F, 3, 0.10F), new Wave(0.02F, 5, -0.14F), new Wave(0.45F, 4, 0.12F)),
            new Band(1.06F, 0.21F, BLUE, 0.95F, new Wave(0.045F, 4, 0.16F), new Wave(0.03F, 7, -0.22F), new Wave(0.45F, 5, -0.18F)),
            new Band(1.12F, 0.13F, 0x0B36E0, 0.85F, new Wave(0.06F, 5, -0.20F), new Wave(0.035F, 9, 0.26F), new Wave(0.45F, 3, 0.24F)),
            new Band(1.01F, 0.085F, LIGHT_BLUE, 1, new Wave(0.05F, 6, 0.24F), new Wave(0.03F, 11, -0.30F), new Wave(0.45F, 7, 0.20F)),
            new Band(1.07F, 0.04F, 0xE4F8FF, 1, new Wave(0.07F, 5, 0.28F), new Wave(0.03F, 13, -0.40F), new Wave(0.45F, 6, -0.32F)),
            new Band(0.98F, 0.03F, 0xBEEBFF, 0.9F, new Wave(0.05F, 7, -0.26F), new Wave(0.025F, 12, 0.38F), new Wave(0.45F, 4, 0.40F))
    };

    /** A wave that goes a whole number of times around, so that its ends always meet. */
    private static final class Wave {
        final float height;
        final int count;
        final float speed;

        Wave(float height, int count, float speed) {
            this.height = height;
            this.count = count;
            this.speed = speed;
        }

        float at(float angle, float time) {
            return height * MathHelper.sin(angle * count + time * speed + count);
        }
    }

    private static final class Band {
        final float radius;
        final float thickness;
        final int color;
        final float alpha;
        final Wave slow;
        final Wave fast;
        /** Makes the band thicker in some places than in others. */
        final Wave swell;

        Band(float radius, float thickness, int color, float alpha, Wave slow, Wave fast, Wave swell) {
            this.radius = radius;
            this.thickness = thickness;
            this.color = color;
            this.alpha = alpha;
            this.slow = slow;
            this.fast = fast;
            this.swell = swell;
        }

        void draw(float width, float height, float time) {
            float[] middle = new float[SEGMENTS + 1];
            float[] half = new float[SEGMENTS + 1];
            for (int i = 0; i <= SEGMENTS; i++) {
                float angle = angle(i);
                middle[i] = radius + slow.at(angle, time) + fast.at(angle, time);
                half[i] = thickness * (1 + swell.at(angle, time));
            }
            strip(width, height, middle, half, -1);
            strip(width, height, middle, half, 1);
        }

        /** Half of the band, solid in its middle and fading towards one side. */
        private void strip(float width, float height, float[] middle, float[] half, int side) {
            BufferBuilder buffer = Tessellator.getInstance().getBuffer();
            buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i <= SEGMENTS; i++) {
                point(buffer, angle(i), middle[i], width, height, color, alpha);
                point(buffer, angle(i), middle[i] + side * half[i], width, height, color, 0);
            }
            Tessellator.getInstance().draw();
        }
    }

    /** Call between {@link Glow#begin} and {@link Glow#end}. */
    static void draw(float width, float height, float time) {
        for (Band band : BANDS) {
            band.draw(width, height, time);
        }
        for (int i = 0; i < WISPS; i++) {
            drawWisp(i, width, height, time);
        }
    }

    private static void drawWisp(int index, float width, float height, float time) {
        float life = (time / 22 + index * 0.37F) % 1;
        float start = index * 2.4F + time * 0.03F;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= WISP_STEPS; i++) {
            float along = (float) i / WISP_STEPS;
            float radius = 1.12F + 0.42F * along * MathHelper.sqrt(along) + 0.02F * MathHelper.sin(along * 14 + time * 0.5F + index);
            float half = 0.03F * (1 - along) + 0.004F;
            float alpha = (1 - along) * MathHelper.sin((float) Math.PI * life);
            point(buffer, start + along * WISP_LENGTH, radius - half, width, height, WISP_COLOR, alpha);
            point(buffer, start + along * WISP_LENGTH, radius + half, width, height, WISP_COLOR, alpha);
        }
        Tessellator.getInstance().draw();
    }

    /** Rings that get pulled into the middle. They are faint, so that the other side stays clear. */
    static void drawSwirls(float width, float height, float time, float strength) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        for (int ring = 0; ring < SWIRLS; ring++) {
            float pulled = (time / 46 + (float) ring / SWIRLS) % 1;
            for (int side = -1; side <= 1; side += 2) {
                buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
                for (int i = 0; i <= SEGMENTS; i++) {
                    float angle = angle(i);
                    float radius = (1 - pulled * 0.75F) * (1 + 0.05F * MathHelper.sin(angle * 5 + time * 0.1F + ring));
                    float alpha = strength * (1 - pulled) * (0.5F + 0.5F * MathHelper.sin(angle * 2 + ring * 2 + time * 0.12F));
                    point(buffer, angle, radius, width, height, LIGHT_BLUE, alpha);
                    point(buffer, angle, radius + side * SWIRL_WIDTH, width, height, LIGHT_BLUE, 0);
                }
                Tessellator.getInstance().draw();
            }
        }
    }

    private static float angle(int segment) {
        return (float) (Math.PI * 2 * segment / SEGMENTS);
    }

    private static void point(BufferBuilder buffer, float angle, float radius, float width, float height, int color, float alpha) {
        Glow.vertex(buffer, MathHelper.cos(angle) * radius * width, MathHelper.sin(angle) * radius * height, color, alpha);
    }

    private BreachRim() {}
}
