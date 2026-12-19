package com.yazzooyazoo.cwflash.network;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.resonance.Moment;
import com.yazzooyazoo.cwflash.resonance.Scene;
import com.yazzooyazoo.cwflash.resonance.breach.EntityBreach;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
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
        CHANNEL.registerMessage(BreachViewMessage.Handler.class, BreachViewMessage.class, 6, Side.CLIENT);
        CHANNEL.registerMessage(EffectMessage.Handler.class, EffectMessage.class, 7, Side.CLIENT);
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

    /** Starts a vision, or updates the one being shown. */
    public static void showScene(EntityPlayerMP viewer, Scene scene, boolean update) {
        CHANNEL.sendTo(new SceneMessage(scene, update), viewer);
    }

    public static void endScene(EntityPlayerMP viewer) {
        CHANNEL.sendTo(new SceneMessage(null, false), viewer);
    }

    /** Shows everyone who can see a breach what is on its other side. */
    public static void showBreachView(EntityBreach breach, World otherWorld, Vec3d otherEnd, EnumFacing facing) {
        CHANNEL.sendToAllTracking(new BreachViewMessage(breach.getEntityId(), otherWorld, otherEnd, facing), breach);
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

    public static void showQuake(EntityPlayerMP player, float range) {
        EffectMessage message = new EffectMessage(EffectMessage.Effect.QUAKE, player, range);
        CHANNEL.sendTo(message, player);
        CHANNEL.sendToAllTracking(message, player);
    }

    /** Shows that someone's powers are out of tune, for this many ticks. */
    public static void showDiscord(EntityLivingBase target, int ticks) {
        EffectMessage message = new EffectMessage(EffectMessage.Effect.DISCORD, target, ticks);
        if (target instanceof EntityPlayerMP) {
            CHANNEL.sendTo(message, (EntityPlayerMP) target);
        }
        CHANNEL.sendToAllTracking(message, target);
    }

    /** Warns a player of someone about to attack them. */
    public static void showDanger(EntityPlayerMP player, EntityLivingBase attacker) {
        CHANNEL.sendTo(new EffectMessage(EffectMessage.Effect.DANGER, attacker, 0), player);
    }

    private ModNetwork() {}
}
