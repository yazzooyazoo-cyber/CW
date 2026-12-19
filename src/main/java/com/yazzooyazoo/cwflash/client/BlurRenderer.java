package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

/** Makes blurring players shake, and hides their name. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class BlurRenderer {
    private static final int AFTERIMAGES = 3;
    private static final double SHAKE = 0.2;
    private static final Random RANDOM = new Random();

    private static final Set<Entity> BLURRING = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean drawingAfterimage;

    public static void setBlurring(int playerId, boolean blurring) {
        Entity player = Minecraft.getMinecraft().world == null ? null : Minecraft.getMinecraft().world.getEntityByID(playerId);
        if (player != null && blurring) {
            BLURRING.add(player);
        } else {
            BLURRING.remove(player);
        }
    }

    @SubscribeEvent
    public static void drawAfterimages(RenderPlayerEvent.Pre event) {
        if (drawingAfterimage || !BLURRING.contains(event.getEntityPlayer())) {
            return;
        }
        AbstractClientPlayer player = (AbstractClientPlayer) event.getEntityPlayer();
        float partialTick = event.getPartialRenderTick();
        float yaw = player.prevRotationYaw + MathHelper.wrapDegrees(player.rotationYaw - player.prevRotationYaw) * partialTick;
        drawingAfterimage = true;
        try {
            for (int i = 0; i < AFTERIMAGES; i++) {
                event.getRenderer().doRender(player, event.getX() + shake(), event.getY() + shake() / 4, event.getZ() + shake(), yaw, partialTick);
            }
        } finally {
            drawingAfterimage = false;
        }
    }

    private static double shake() {
        return (RANDOM.nextDouble() * 2 - 1) * SHAKE;
    }

    @SubscribeEvent
    public static void hideName(RenderLivingEvent.Specials.Pre<?> event) {
        if (BLURRING.contains(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private BlurRenderer() {}
}
