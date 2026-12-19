package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.resonance.EchoBody;
import com.yazzooyazoo.cwflash.resonance.OpenVision;
import com.yazzooyazoo.cwflash.resonance.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * A small model of another place, floating where the player was looking. They can walk around it. When it is kept up
 * to date, whoever it is about stays in the middle and the world moves past them.
 */
class SceneVision extends Visions.Vision {
    static final int LIFETIME = OpenVision.TICKS;
    private static final float SCALE = 0.11F;
    private static final float GROW_TICKS = 10;
    private static final double DISTANCE = 2.2;
    private static final int LIGHT = 15;
    private static final int MARKS = 3;
    /** Compared to the blocks in the model. */
    private static final float LABEL_SIZE = 0.11F;

    private final Vec3d place;
    private final EchoBodies bodies = new EchoBodies();
    private Scene scene;
    private EchoBlocks blocks;

    SceneVision(Scene scene) {
        super(LIFETIME);
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        Vec3d ahead = Vec3d.fromPitchYaw(0, player.rotationYaw).scale(DISTANCE);
        place = player.getPositionVector().add(ahead).addVector(0, 0.7, 0);
        update(scene);
    }

    void update(Scene newer) {
        if (scene == null || !scene.hasSameBlocks(newer)) {
            end();
            blocks = EchoBlocks.evenlyLit(newer.positions(), newer::getBlock, LIGHT);
        }
        scene = newer;
        bodies.set(newer.bodies, new Vec3d(newer.corner), OpenVision.TICKS_BETWEEN_UPDATES);
    }

    void fadeOut() {
        age = Math.max(age, LIFETIME - (int) GROW_TICKS);
    }

    @Override
    void tick() {
        bodies.tick();
    }

    @Override
    void draw(float age, float partialTicks) {
        float size = MathHelper.clamp(Math.min(age, LIFETIME - age) / GROW_TICKS, 0.01F, 1);
        Vec3d corner = new Vec3d(scene.corner);
        Vec3d middle = corner.addVector(Scene.WIDTH / 2.0, Scene.BELOW, Scene.WIDTH / 2.0);
        for (EchoBody body : scene.bodies) {
            if (body.target && bodies.find(body.entityId, partialTicks) != null) {
                middle = bodies.find(body.entityId, partialTicks);
                break;
            }
        }
        Visions.moveTo(place);
        GlStateManager.scale(SCALE * size, SCALE * size, SCALE * size);

        GlStateManager.pushMatrix();
        GlStateManager.translate(corner.x - middle.x, corner.y - middle.y + Scene.BELOW, corner.z - middle.z);
        blocks.draw();
        bodies.draw(corner, partialTicks, LIGHT);
        Glow.begin();
        for (EchoBody body : scene.bodies) {
            Vec3d feet = body.target ? bodies.find(body.entityId, partialTicks) : null;
            if (feet != null) {
                drawMark(feet.subtract(corner), age);
            }
        }
        Glow.end();
        GlStateManager.popMatrix();

        Glow.begin();
        double half = Scene.WIDTH / 2.0;
        Glow.boxOutline(new AxisAlignedBB(-half, 0, -half, half, scene.height, half).grow(0.5), Visions.VIOLET, 0.6F, 2);
        Glow.end();
        GlStateManager.translate(0, scene.height + 2.5F, 0);
        Glow.label(scene.name, LABEL_SIZE);
    }

    /** Rings around whoever the vision is about. */
    private static void drawMark(Vec3d feet, float age) {
        for (int i = 0; i < MARKS; i++) {
            float spread = (age / 30 + (float) i / MARKS) % 1;
            GlStateManager.pushMatrix();
            GlStateManager.translate(feet.x, feet.y + 0.06 + i * 0.01, feet.z);
            GlStateManager.rotate(-90, 1, 0, 0);
            Glow.ring(0.5F + spread * 1.5F, 0.5F + spread * 1.5F, 0.85F, 1, Visions.GOLD, 0, Visions.GOLD, 1 - spread, 0.03F, age);
            GlStateManager.popMatrix();
        }
    }

    @Override
    void end() {
        if (blocks != null) {
            blocks.free();
            blocks = null;
        }
    }
}
