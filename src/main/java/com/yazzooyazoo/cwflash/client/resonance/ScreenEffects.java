package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModSounds;
import com.yazzooyazoo.cwflash.resonance.EchoGoggles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/** What abilities do to the player's own screen: rippling edges, shaking, a short zoom and flashes of danger. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class ScreenEffects {
    private static final ResourceLocation VISION_EDGES = CWFlash.id("textures/gui/vision_edges.png");
    private static final ResourceLocation DANGER = CWFlash.id("textures/gui/danger.png");
    private static final ResourceLocation GOGGLES = CWFlash.id("textures/gui/echo_goggles.png");
    private static final int DANGER_TICKS = 30;
    private static final int ZOOM_TICKS = 12;
    private static final int VISION_FADE_TICKS = 15;
    private static final double SHAKE_DISTANCE = 24;

    private static int visionAge;
    private static int visionTicks;
    private static int shakeTicks;
    private static float shakeStrength;
    private static int dangerTicks;
    private static Vec3d dangerFrom = Vec3d.ZERO;

    static void startVision(int ticks) {
        visionAge = 0;
        visionTicks = ticks;
    }

    static void endVision() {
        visionTicks = Math.min(visionTicks, VISION_FADE_TICKS);
    }

    /** Weaker the further away it is. */
    static void shake(Vec3d from, float strength, int ticks) {
        double distance = Minecraft.getMinecraft().player.getPositionVector().distanceTo(from);
        if (distance < SHAKE_DISTANCE) {
            shakeStrength = strength * (float) (1 - distance / SHAKE_DISTANCE);
            shakeTicks = ticks;
        }
    }

    static void flashDanger(Vec3d from) {
        dangerFrom = from;
        dangerTicks = DANGER_TICKS;
        Minecraft.getMinecraft().player.playSound(ModSounds.DANGER, 0.7F, 1);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Minecraft.getMinecraft().isGamePaused()) {
            visionAge++;
            visionTicks = Math.max(0, visionTicks - 1);
            shakeTicks = Math.max(0, shakeTicks - 1);
            dangerTicks = Math.max(0, dangerTicks - 1);
        }
    }

    @SubscribeEvent
    public static void shakeCamera(EntityViewRenderEvent.CameraSetup event) {
        if (CWConfig.screenEffects && shakeTicks > 0) {
            float time = (float) (Minecraft.getMinecraft().player.ticksExisted + event.getRenderPartialTicks());
            float strength = shakeStrength * Math.min(1, shakeTicks / 10F);
            event.setRoll(event.getRoll() + strength * 2 * MathHelper.sin(time * 2.9F));
            event.setPitch(event.getPitch() + strength * MathHelper.sin(time * 3.7F));
        }
    }

    /** The view is pulled in for a moment when a vision starts. */
    @SubscribeEvent
    public static void zoom(EntityViewRenderEvent.FOVModifier event) {
        float age = visionAge + (float) event.getRenderPartialTicks();
        if (CWConfig.screenEffects && visionTicks > 0 && age < ZOOM_TICKS) {
            event.setFOV(event.getFOV() * (1 - 0.25F * MathHelper.sin((float) Math.PI * age / ZOOM_TICKS)));
        }
    }

    @SubscribeEvent
    public static void drawEdges(RenderGameOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (event.getType() != RenderGameOverlayEvent.ElementType.HELMET || mc.gameSettings.thirdPersonView != 0) {
            return;
        }
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        if (EchoGoggles.isWornBy(player)) {
            cover(event.getResolution(), GOGGLES, 1, 0);
        }
        float age = visionAge + event.getPartialTicks();
        if (CWConfig.screenEffects && visionTicks > 0) {
            float strength = Math.min(1, Math.min(age / 6, (float) visionTicks / VISION_FADE_TICKS));
            cover(event.getResolution(), VISION_EDGES, strength * (0.6F + 0.15F * MathHelper.sin(age * 0.35F)), 0.03F + 0.03F * MathHelper.sin(age * 0.2F));
        }
        if (dangerTicks > 0) {
            drawDanger(event.getResolution(), player, (dangerTicks - event.getPartialTicks()) / DANGER_TICKS);
        }
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
    }

    /** Stretches a picture over the whole screen, and a little past its edges. */
    private static void cover(ScaledResolution screen, ResourceLocation texture, float alpha, float past) {
        int width = screen.getScaledWidth();
        int height = screen.getScaledHeight();
        int extraX = Math.round(width * past);
        int extraY = Math.round(height * past);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GlStateManager.color(1, 1, 1, alpha);
        Gui.drawScaledCustomSizeModalRect(-extraX, -extraY, 0, 0, 1, 1, width + extraX * 2, height + extraY * 2, 1, 1);
    }

    /** An arc on the side the danger is coming from: at the bottom when it is behind. */
    private static void drawDanger(ScaledResolution screen, EntityPlayerSP player, float strength) {
        Vec3d way = dangerFrom.subtract(player.getPositionVector());
        float angle = (float) Math.toDegrees(Math.atan2(-way.x, way.z)) - player.rotationYaw;
        int size = Math.round(screen.getScaledHeight() * 0.95F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(DANGER);
        GlStateManager.pushMatrix();
        GlStateManager.translate(screen.getScaledWidth() / 2F, screen.getScaledHeight() / 2F, 0);
        GlStateManager.rotate(angle, 0, 0, 1);
        GlStateManager.color(1, 1, 1, MathHelper.clamp(strength * 2, 0, 1));
        Gui.drawScaledCustomSizeModalRect(-size / 2, -size / 2, 0, 0, 1, 1, size, size, 1, 1);
        GlStateManager.popMatrix();
    }

    private ScreenEffects() {}
}
