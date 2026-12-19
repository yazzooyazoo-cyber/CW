package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.resonance.EchoBody;
import com.yazzooyazoo.cwflash.resonance.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** A small model of another place, floating where the player was looking. They can walk around it. */
class SceneVision extends Visions.Vision {
    private static final int LIFETIME = 15 * 20;
    private static final float SCALE = 0.11F;
    private static final float GROW_TICKS = 10;
    private static final double DISTANCE = 2.2;
    private static final int MARK = 3;
    /** Compared to the blocks in the model. */
    private static final float LABEL_SIZE = 0.11F;

    private final Scene scene;
    private final Vec3d place;
    private final EchoBlocks blocks;
    private final EchoBodies bodies = new EchoBodies();

    SceneVision(Scene scene) {
        super(LIFETIME);
        this.scene = scene;
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        Vec3d ahead = Vec3d.fromPitchYaw(0, player.rotationYaw).scale(DISTANCE);
        place = player.getPositionVector().add(ahead).addVector(0, 0.7, 0);
        blocks = new EchoBlocks(BlockPos.getAllInBox(0, 0, 0, Scene.WIDTH - 1, scene.height - 1, Scene.WIDTH - 1), scene::getBlock);
        scene.bodies.forEach(bodies::add);
    }

    @Override
    void draw(float age, float partialTicks) {
        float size = MathHelper.clamp(Math.min(age, LIFETIME - age) / GROW_TICKS, 0.01F, 1);
        Visions.moveTo(place);
        GlStateManager.scale(SCALE * size, SCALE * size, SCALE * size);
        GlStateManager.translate(-Scene.WIDTH / 2F, 0, -Scene.WIDTH / 2F);

        blocks.draw();
        bodies.draw();

        Glow.begin();
        Glow.boxOutline(new AxisAlignedBB(0, 0, 0, Scene.WIDTH, scene.height, Scene.WIDTH).grow(0.05), Visions.VIOLET, 0.6F, 2);
        for (EchoBody body : scene.bodies) {
            if (body.target) {
                drawMark(body.offset, age);
            }
        }
        Glow.end();
        GlStateManager.translate(Scene.WIDTH / 2F, scene.height + 2.5F, Scene.WIDTH / 2F);
        Glow.label(scene.name, LABEL_SIZE);
    }

    /** Rings around whoever the vision is about. */
    private void drawMark(Vec3d feet, float age) {
        for (int i = 0; i < MARK; i++) {
            float spread = (age / 30 + (float) i / MARK) % 1;
            GlStateManager.pushMatrix();
            GlStateManager.translate(feet.x, feet.y + 0.06 + i * 0.01, feet.z);
            GlStateManager.rotate(-90, 1, 0, 0);
            Glow.ring(0.5F + spread * 1.5F, 0.5F + spread * 1.5F, 0.85F, 1, Visions.GOLD, 0, Visions.GOLD, 1 - spread, 0.03F, age);
            GlStateManager.popMatrix();
        }
    }

    @Override
    void end() {
        blocks.free();
    }
}
