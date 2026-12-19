package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.resonance.AbilityBarrier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Ripples in the air in front of anyone holding up a barrier. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class BarrierRenderer {
    private static final int RIPPLES = 4;
    private static final float SIZE = 1.25F;
    private static final double DISTANCE = 1.5;

    @SubscribeEvent
    public static void draw(RenderWorldLastEvent event) {
        float partialTicks = event.getPartialTicks();
        for (EntityPlayer player : Minecraft.getMinecraft().world.playerEntities) {
            if (!AbilityBarrier.isUp(player)) {
                continue;
            }
            float age = player.ticksExisted + partialTicks;
            GlStateManager.pushMatrix();
            Vec3d look = player.getLook(partialTicks);
            Visions.moveTo(player.getPositionEyes(partialTicks).addVector(0, -0.25, 0).add(look.scale(DISTANCE)));
            GlStateManager.rotate(-player.rotationYaw, 0, 1, 0);
            GlStateManager.rotate(player.rotationPitch, 1, 0, 0);
            Glow.begin();
            Glow.ring(SIZE, SIZE, 0, 1, Visions.VIOLET, 0.05F, Visions.VIOLET, 0.22F, 0.02F, age);
            for (int i = 0; i < RIPPLES; i++) {
                float spread = (age / 14 + (float) i / RIPPLES) % 1;
                Glow.ring(SIZE, SIZE, spread * 0.92F, spread, Visions.GOLD, 0, Visions.GOLD, 0.35F * (1 - spread), 0.02F, age);
            }
            Glow.ring(SIZE, SIZE, 0.94F, 1, Visions.VIOLET, 0, Visions.GOLD, 0.8F, 0.02F, age);
            Glow.end();
            GlStateManager.popMatrix();
        }
    }

    private BarrierRenderer() {}
}
