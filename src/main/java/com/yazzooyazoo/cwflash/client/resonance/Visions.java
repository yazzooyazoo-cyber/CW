package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.network.EffectMessage;
import com.yazzooyazoo.cwflash.network.PulseMessage;
import com.yazzooyazoo.cwflash.resonance.EchoGoggles;
import com.yazzooyazoo.cwflash.resonance.Moment;
import com.yazzooyazoo.cwflash.resonance.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Everything the Resonance power draws in the world for a short time. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class Visions {
    static final int VIOLET = 0x9B4DFF;
    static final int GOLD = 0xFFC247;

    private static final List<Vision> ACTIVE = new ArrayList<>();
    private static World lastWorld;

    /** Something drawn for a while. Drawing starts at the camera, so places are given to {@link #moveTo}. */
    abstract static class Vision {
        final int lifetime;
        int age;

        Vision(int lifetime) {
            this.lifetime = lifetime;
        }

        void tick() {}

        abstract void draw(float age, float partialTicks);

        /** Called when it ends, to free anything kept on the graphics card. */
        void end() {}
    }

    /** A null scene ends the vision. An update is ignored if its vision is already over. */
    public static void showScene(Scene scene, boolean update) {
        SceneVision current = null;
        for (Vision vision : ACTIVE) {
            if (vision instanceof SceneVision) {
                current = (SceneVision) vision;
            }
        }
        if (scene == null) {
            if (current != null) {
                current.fadeOut();
                ScreenEffects.endVision();
            }
        } else if (!update) {
            replace(new SceneVision(scene));
            ScreenEffects.startVision(SceneVision.LIFETIME);
        } else if (current != null) {
            current.update(scene);
        }
    }

    public static void showEffect(EffectMessage.Effect effect, int entityId, Vec3d pos, float amount) {
        switch (effect) {
            case QUAKE:
                ACTIVE.add(new QuakeVision(pos, amount));
                ScreenEffects.shake(pos, 1.2F, 30);
                break;
            case DISCORD:
                ACTIVE.add(new DiscordVision(entityId, (int) amount));
                break;
            case DANGER:
                ScreenEffects.flashDanger(pos);
                if (EchoGoggles.isWornBy(Minecraft.getMinecraft().player)) {
                    PulseMessage attacker = new PulseMessage();
                    attacker.living.add(entityId);
                    showPulse(attacker);
                }
                break;
        }
    }

    public static void showPast(List<Moment> moments) {
        replace(new PastVision(moments));
        ScreenEffects.startVision(PastVision.LIFETIME);
    }

    public static void showPulse(PulseMessage felt) {
        replace(new PulseVision(felt));
    }

    public static void showShockwave(Vec3d start, float yaw, float pitch, float range) {
        ACTIVE.add(new ShockwaveVision(start, yaw, pitch, range));
        ScreenEffects.shake(start, 0.7F, 10);
    }

    /** Only one vision of each kind is shown at a time. */
    private static void replace(Vision vision) {
        ACTIVE.removeIf(old -> {
            boolean same = old.getClass() == vision.getClass();
            if (same) {
                old.end();
            }
            return same;
        });
        ACTIVE.add(vision);
    }

    static void moveTo(Vec3d place) {
        RenderManager camera = Minecraft.getMinecraft().getRenderManager();
        GlStateManager.translate(place.x - camera.viewerPosX, place.y - camera.viewerPosY, place.z - camera.viewerPosZ);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().isGamePaused()) {
            return;
        }
        boolean worldChanged = Minecraft.getMinecraft().world != lastWorld;
        lastWorld = Minecraft.getMinecraft().world;
        for (Iterator<Vision> visions = ACTIVE.iterator(); visions.hasNext();) {
            Vision vision = visions.next();
            vision.tick();
            if (worldChanged || ++vision.age >= vision.lifetime) {
                vision.end();
                visions.remove();
            }
        }
    }

    @SubscribeEvent
    public static void draw(RenderWorldLastEvent event) {
        for (Vision vision : ACTIVE) {
            GlStateManager.pushMatrix();
            vision.draw(vision.age + event.getPartialTicks(), event.getPartialTicks());
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1, 1, 1, 1);
    }

    private Visions() {}
}
