package com.yazzooyazoo.cwflash.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStyle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;
import java.util.Random;

/** Makes phasing and blurring players shake, and hides their name so nobody can tell who they are. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Dist.CLIENT)
public final class VibrationRenderer {
    private static final double MAX_SHAKE = 0.25;
    private static final Random RANDOM = new Random();

    private static boolean drawingAfterimage;

    private static Optional<SpeedsterPower> vibrating(Player player) {
        return PlayerPower.find(player, SpeedsterPower.class)
                .filter(speedster -> speedster.getStats().isPhasing() || speedster.getStats().isBlurring());
    }

    @SubscribeEvent
    public static void drawAfterimages(RenderPlayerEvent.Pre event) {
        if (drawingAfterimage || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        vibrating(player).ifPresent(speedster -> {
            drawingAfterimage = true;
            try {
                drawAfterimages(event, player, speedster.getStyle());
            } finally {
                drawingAfterimage = false;
            }
        });
    }

    private static void drawAfterimages(RenderPlayerEvent.Pre event, AbstractClientPlayer player, SpeedsterStyle style) {
        float yaw = Mth.rotLerp(event.getPartialTick(), player.yRotO, player.getYRot());
        double shake = MAX_SHAKE * style.getVibration();
        PoseStack pose = event.getPoseStack();
        for (int i = 0; i < style.getAfterimages(); i++) {
            pose.pushPose();
            pose.translate((RANDOM.nextDouble() - 0.5) * 2 * shake, (RANDOM.nextDouble() - 0.5) * 0.5 * shake,
                    (RANDOM.nextDouble() - 0.5) * 2 * shake);
            event.getRenderer().render(player, yaw, event.getPartialTick(), pose, event.getMultiBufferSource(), event.getPackedLight());
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void hideName(RenderNameTagEvent event) {
        if (event.getEntity() instanceof Player player && vibrating(player).isPresent()) {
            event.setResult(Event.Result.DENY);
        }
    }

    private VibrationRenderer() {}
}
