package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.resonance.Moment;
import com.yazzooyazoo.cwflash.resonance.Scene;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.List;

/** Messages between the server and players' games. */
public final class ModNetwork {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(CWFlash.MOD_ID);

    public static void register() {
        CHANNEL.registerMessage(KeyMessage.Handler.class, KeyMessage.class, 0, Side.SERVER);
        CHANNEL.registerMessage(BlurMessage.Handler.class, BlurMessage.class, 1, Side.CLIENT);
        CHANNEL.registerMessage(SceneMessage.Handler.class, SceneMessage.class, 2, Side.CLIENT);
        CHANNEL.registerMessage(PastMessage.Handler.class, PastMessage.class, 3, Side.CLIENT);
        CHANNEL.registerMessage(PulseMessage.Handler.class, PulseMessage.class, 4, Side.CLIENT);
        CHANNEL.registerMessage(ShockwaveMessage.Handler.class, ShockwaveMessage.class, 5, Side.CLIENT);
    }

    /** Tells the server that one of the addon's keys was pressed. Client only. */
    public static void sendKey(KeyMessage.Key key) {
        CHANNEL.sendToServer(new KeyMessage(key));
    }

    /** Shows or hides a player's blur for themselves and everyone who can see them. */
    public static void showBlur(EntityPlayerMP player, boolean blurring) {
        CHANNEL.sendTo(new BlurMessage(player.getEntityId(), blurring), player);
        CHANNEL.sendToAllTracking(new BlurMessage(player.getEntityId(), blurring), player);
    }

    public static void showBlurTo(EntityPlayerMP viewer, Entity player, boolean blurring) {
        CHANNEL.sendTo(new BlurMessage(player.getEntityId(), blurring), viewer);
    }

    public static void showScene(EntityPlayerMP viewer, Scene scene) {
        CHANNEL.sendTo(new SceneMessage(scene), viewer);
    }

    public static void showPast(EntityPlayerMP viewer, List<Moment> moments) {
        CHANNEL.sendTo(new PastMessage(moments), viewer);
    }

    public static void showPulse(EntityPlayerMP viewer, PulseMessage felt) {
        CHANNEL.sendTo(felt, viewer);
    }

    /** Draws a player's shockwave for themselves and everyone who can see them. */
    public static void showShockwave(EntityPlayerMP player, double range) {
        CHANNEL.sendTo(new ShockwaveMessage(player, range), player);
        CHANNEL.sendToAllTracking(new ShockwaveMessage(player, range), player);
    }

    private ModNetwork() {}
}
