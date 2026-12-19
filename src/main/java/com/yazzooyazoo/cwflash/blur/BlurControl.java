package com.yazzooyazoo.cwflash.blur;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.Speedsters;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.resonance.AbilityDiscord;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Vibrating on the spot so that nobody can tell who you are. Server side. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class BlurControl {
    private static final int CHECK_INTERVAL_TICKS = 20;

    private static final Set<EntityPlayer> BLURRING = Collections.newSetFromMap(new WeakHashMap<>());

    public static void toggle(EntityPlayerMP player) {
        boolean start = !BLURRING.contains(player);
        if (start && (!Speedsters.isSpeedster(player) || AbilityDiscord.isOutOfTune(player))) {
            player.sendStatusMessage(new TextComponentTranslation("message.cwflash.blur_locked"), true);
            return;
        }
        setBlurring(player, start);
        player.sendStatusMessage(new TextComponentTranslation(start ? "message.cwflash.blur_on" : "message.cwflash.blur_off"), true);
    }

    public static boolean isBlurring(EntityPlayer player) {
        return BLURRING.contains(player);
    }

    public static void stop(EntityPlayerMP player) {
        if (BLURRING.contains(player)) {
            setBlurring(player, false);
        }
    }

    private static void setBlurring(EntityPlayerMP player, boolean blurring) {
        if (blurring) {
            BLURRING.add(player);
        } else {
            BLURRING.remove(player);
        }
        ModNetwork.showBlur(player, blurring);
    }

    /** Stops the blur if the player loses their powers. */
    @SubscribeEvent
    public static void checkPowers(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase == TickEvent.Phase.END && player instanceof EntityPlayerMP && player.ticksExisted % CHECK_INTERVAL_TICKS == 0
                && BLURRING.contains(player) && !Speedsters.isSpeedster(player)) {
            setBlurring((EntityPlayerMP) player, false);
        }
    }

    /** When a blurring player comes into view of another, tell the viewer. */
    @SubscribeEvent
    public static void tellNewViewer(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityPlayerMP && BLURRING.contains(event.getTarget())) {
            ModNetwork.showBlurTo((EntityPlayerMP) event.getEntityPlayer(), event.getTarget(), true);
        }
    }

    private BlurControl() {}
}
