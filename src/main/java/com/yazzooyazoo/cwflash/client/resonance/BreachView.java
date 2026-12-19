package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.resonance.Scene;
import com.yazzooyazoo.cwflash.resonance.breach.EntityBreach;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * The place on the other side of a breach, drawn so that the breach looks like a hole into it. It is a copy the
 * server sends a few times a second, and it fades into the sky's colour where the copy ends.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class BreachView {
    private static final int TICKS_BETWEEN_UPDATES = 10;
    private static final float FOG_START = 7;
    private static final float FOG_END = 14;

    private static final Map<Integer, BreachView> VIEWS = new HashMap<>();
    private static final DoubleBuffer PLANE = GLAllocation.createDirectByteBuffer(4 * 8).asDoubleBuffer();
    private static final FloatBuffer FOG_COLOR = GLAllocation.createDirectFloatBuffer(4);

    private final EchoBodies bodies = new EchoBodies();
    private Scene scene;
    private EchoBlocks blocks;
    private Vec3d end;
    private EnumFacing facing;
    private int sky;

    public static void receive(int breachId, Scene scene, Vec3d end, EnumFacing facing, int sky) {
        if (!CWConfig.seeThroughBreaches || Minecraft.getMinecraft().world == null) {
            return;
        }
        BreachView view = VIEWS.computeIfAbsent(breachId, id -> new BreachView());
        if (view.scene == null || !view.scene.hasSameBlocks(scene)) {
            view.free();
            view.blocks = EchoBlocks.evenlyLit(scene.positions(), scene::getBlock, scene.light);
        }
        view.scene = scene;
        view.end = end;
        view.facing = facing;
        view.sky = sky;
        view.bodies.set(scene.bodies, new Vec3d(scene.corner), TICKS_BETWEEN_UPDATES);
        // A stencil is what keeps the view inside the opening. Minecraft doesn't have one until asked
        Framebuffer screen = Minecraft.getMinecraft().getFramebuffer();
        if (!screen.isStencilEnabled()) {
            screen.enableStencil();
        }
    }

    /** The view through a breach, or null if there is none or the player is behind it. */
    static BreachView of(EntityBreach breach) {
        BreachView view = VIEWS.get(breach.getEntityId());
        if (view == null || !breach.isLinked() || !Minecraft.getMinecraft().getFramebuffer().isStencilEnabled()) {
            return null;
        }
        return toCamera(breach).dotProduct(new Vec3d(breach.getFacing().getDirectionVec())) > 0 ? view : null;
    }

    /** The way from a breach to the player's eyes, or to the camera behind them. Drawing starts at their feet instead. */
    private static Vec3d toCamera(EntityBreach breach) {
        RenderManager feet = Minecraft.getMinecraft().getRenderManager();
        return new Vec3d(feet.viewerPosX, feet.viewerPosY, feet.viewerPosZ).add(ActiveRenderInfo.getCameraPosition())
                .subtract(breach.getPositionVector());
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || VIEWS.isEmpty() || mc.isGamePaused()) {
            return;
        }
        VIEWS.entrySet().removeIf(entry -> {
            Entity breach = mc.world == null ? null : mc.world.getEntityByID(entry.getKey());
            boolean gone = !(breach instanceof EntityBreach) || breach.isDead;
            if (gone) {
                entry.getValue().free();
            } else {
                entry.getValue().bodies.tick();
            }
            return gone;
        });
    }

    /** Turns the current place so that forwards is out of an opening facing this way. */
    static void turnTo(EnumFacing facing) {
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            GlStateManager.rotate(facing == EnumFacing.UP ? -90 : 90, 1, 0, 0);
        } else {
            GlStateManager.rotate(-facing.getHorizontalAngle(), 0, 1, 0);
        }
    }

    private static void turnBackFrom(EnumFacing facing) {
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            GlStateManager.rotate(facing == EnumFacing.UP ? 90 : -90, 1, 0, 0);
        } else {
            GlStateManager.rotate(facing.getHorizontalAngle(), 0, 1, 0);
        }
    }

    /**
     * Draws the view inside an oval, which faces along z at the current place.
     * The stencil remembers where the oval can be seen, so that nothing is drawn outside it.
     */
    void draw(EntityBreach breach, float width, float height, float age, float partialTicks) {
        GL11.glPushAttrib(GL11.GL_STENCIL_BUFFER_BIT | GL11.GL_FOG_BIT | GL11.GL_TRANSFORM_BIT);
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        GL11.glStencilMask(0xFF);
        GL11.glClearStencil(0);
        GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);
        GL11.glStencilFunc(GL11.GL_ALWAYS, 1, 0xFF);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_REPLACE);
        GlStateManager.colorMask(false, false, false, false);
        drawOval(width, height, age, false);
        GlStateManager.colorMask(true, true, true, true);
        GL11.glStencilFunc(GL11.GL_EQUAL, 1, 0xFF);
        GL11.glStencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);

        // The sky, as far away as possible, so that everything else is in front of it
        GlStateManager.depthFunc(GL11.GL_ALWAYS);
        GL11.glDepthRange(1, 1);
        drawOval(width, height, age, true);
        GL11.glDepthRange(0, 1);
        GlStateManager.depthFunc(GL11.GL_LEQUAL);

        startFog((float) toCamera(breach).lengthVector());
        PLANE.clear();
        PLANE.put(0).put(0).put(-1).put(0.02).flip();
        GL11.glClipPlane(GL11.GL_CLIP_PLANE0, PLANE);
        GL11.glEnable(GL11.GL_CLIP_PLANE0);
        GlStateManager.pushMatrix();
        GlStateManager.rotate(180, 0, 1, 0);
        turnBackFrom(facing);
        Vec3d corner = new Vec3d(scene.corner);
        GlStateManager.translate(corner.x - end.x, corner.y - end.y, corner.z - end.z);
        GlStateManager.disableBlend();
        blocks.draw();
        bodies.draw(corner, partialTicks, scene.light);
        GlStateManager.popMatrix();
        GL11.glDisable(GL11.GL_CLIP_PLANE0);
        GL11.glDisable(GL11.GL_FOG);

        // From here on the opening counts as solid, so that nothing behind it is drawn over the view
        GlStateManager.depthFunc(GL11.GL_ALWAYS);
        GlStateManager.colorMask(false, false, false, false);
        drawOval(width, height, age, true);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GL11.glPopAttrib();

        Minecraft.getMinecraft().entityRenderer.enableLightmap();
        RenderHelper.enableStandardItemLighting();
    }

    private void drawOval(float width, float height, float age, boolean writeDepth) {
        Glow.begin();
        GlStateManager.depthMask(writeDepth);
        Glow.ring(width, height, 0, 0.97F, sky, 1, sky, 1, 0.04F, age);
        Glow.end();
    }

    private void startFog(float cameraDistance) {
        FOG_COLOR.clear();
        FOG_COLOR.put(Glow.red(sky)).put(Glow.green(sky)).put(Glow.blue(sky)).put(1).flip();
        GL11.glEnable(GL11.GL_FOG);
        GL11.glFogi(GL11.GL_FOG_MODE, GL11.GL_LINEAR);
        GL11.glFogf(GL11.GL_FOG_START, cameraDistance + FOG_START);
        GL11.glFogf(GL11.GL_FOG_END, cameraDistance + FOG_END);
        GL11.glFog(GL11.GL_FOG_COLOR, FOG_COLOR);
    }

    private void free() {
        if (blocks != null) {
            blocks.free();
            blocks = null;
        }
    }

    private BreachView() {}
}
