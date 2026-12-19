package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.resonance.EchoGoggles;
import com.yazzooyazoo.cwflash.resonance.breach.EntityBreach;
import lucraft.mods.lucraftcore.superpowers.SuperpowerHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

/** What only the Echo Goggles show: a trail of echoes behind everything that walks by, and breaches through walls. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class GogglesSight {
    private static final double RANGE = 40;
    private static final double STEP = 0.7;
    private static final int STEP_TICKS = 30 * 20;
    private static final int MOST_STEPS = 1500;

    private static final class Step {
        final Vec3d pos;
        final Vec3d way;
        final int color;
        final long time;

        Step(Vec3d pos, Vec3d way, int color, long time) {
            this.pos = pos;
            this.way = way;
            this.color = color;
            this.time = time;
        }
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final Map<Entity, Vec3d> LAST_STEP = new WeakHashMap<>();

    @SubscribeEvent
    public static void followSteps(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (event.phase != TickEvent.Phase.END || mc.isGamePaused()) {
            return;
        }
        if (player == null || !EchoGoggles.isWornBy(player)) {
            STEPS.clear();
            LAST_STEP.clear();
            return;
        }
        long time = mc.world.getTotalWorldTime();
        while (!STEPS.isEmpty() && (time - STEPS.peekFirst().time > STEP_TICKS || time < STEPS.peekFirst().time || STEPS.size() > MOST_STEPS)) {
            STEPS.removeFirst();
        }
        for (Entity entity : mc.world.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase) || entity == player || !entity.onGround || entity.getDistanceSq(player) > RANGE * RANGE) {
                continue;
            }
            Vec3d pos = entity.getPositionVector();
            Vec3d last = LAST_STEP.get(entity);
            if (last == null || last.distanceTo(pos) > STEP) {
                LAST_STEP.put(entity, pos);
                if (last != null) {
                    STEPS.addLast(new Step(pos, new Vec3d(pos.x - last.x, 0, pos.z - last.z).normalize(),
                            SuperpowerHandler.hasSuperpower((EntityLivingBase) entity) ? Visions.VIOLET : Visions.GOLD, time));
                }
            }
        }
    }

    @SubscribeEvent
    public static void draw(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || !EchoGoggles.isWornBy(mc.player)) {
            return;
        }
        if (!STEPS.isEmpty()) {
            drawSteps(mc.world.getTotalWorldTime() + event.getPartialTicks());
        }
        for (Entity entity : mc.world.loadedEntityList) {
            if (entity instanceof EntityBreach && isBehindWall(mc, entity)) {
                GlStateManager.pushMatrix();
                Visions.moveTo(entity.getPositionVector());
                GlStateManager.disableDepth();
                Glow.begin();
                Glow.boxOutline(new AxisAlignedBB(-0.8, -0.8, -0.8, 0.8, 0.8, 0.8), BreachRim.LIGHT_BLUE, 0.7F, 2);
                Glow.end();
                GlStateManager.enableDepth();
                GlStateManager.popMatrix();
            }
        }
    }

    private static boolean isBehindWall(Minecraft mc, Entity entity) {
        return mc.world.rayTraceBlocks(mc.player.getPositionEyes(1), entity.getPositionVector(), false, true, false) != null;
    }

    /** Each step is an arrowhead on the ground that points the way they went, and fades with time. */
    private static void drawSteps(float time) {
        RenderManager camera = Minecraft.getMinecraft().getRenderManager();
        Glow.begin();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (Step step : STEPS) {
            float alpha = 0.85F * Math.max(0, 1 - (time - step.time) / STEP_TICKS);
            double x = step.pos.x - camera.viewerPosX;
            double y = step.pos.y - camera.viewerPosY + 0.03;
            double z = step.pos.z - camera.viewerPosZ;
            corner(buffer, x + step.way.x * 0.36, y, z + step.way.z * 0.36, step.color, alpha);
            corner(buffer, x - step.way.x * 0.16 - step.way.z * 0.26, y, z - step.way.z * 0.16 + step.way.x * 0.26, step.color, alpha * 0.2F);
            corner(buffer, x - step.way.x * 0.16 + step.way.z * 0.26, y, z - step.way.z * 0.16 - step.way.x * 0.26, step.color, alpha * 0.2F);
        }
        Tessellator.getInstance().draw();
        Glow.end();
    }

    private static void corner(BufferBuilder buffer, double x, double y, double z, int color, float alpha) {
        buffer.pos(x, y, z).color(Glow.red(color), Glow.green(color), Glow.blue(color), alpha).endVertex();
    }

    private GogglesSight() {}
}
