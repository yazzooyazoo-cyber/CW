package com.yazzooyazoo.cwflash.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStats;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/** Draws all speedster lightning: running trails, sparks on the body and thrown bolts. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Dist.CLIENT)
public final class LightningRenderer {
    /** The bolts change shape this often. */
    private static final int TICKS_PER_SHAPE = 2;
    private static final int THROWN_BOLT_TICKS = 8;
    private static final int SPARKS = 3;
    private static final double MIN_MOVE = 0.05;
    private static final double TELEPORT_DISTANCE = 16;

    private static final double CORE_WIDTH = 0.015;
    private static final double GLOW_WIDTH = 0.06;

    /** Where each running speedster has been, newest first. Forgotten when the player unloads. */
    private static final Map<Player, Deque<Vec3>> TRAILS = new WeakHashMap<>();
    private static final List<ThrownBolt> THROWN_BOLTS = new ArrayList<>();

    private record ThrownBolt(Vec3 from, Vec3 to, SpeedsterStyle style, long startTime) {}

    static void addThrownBolt(Vec3 from, Vec3 to, SpeedsterStyle style) {
        THROWN_BOLTS.add(new ThrownBolt(from, to, style, Minecraft.getInstance().level.getGameTime()));
    }

    @SubscribeEvent
    public static void recordTrails(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || minecraft.isPaused()) {
            return;
        }
        if (minecraft.level == null) {
            TRAILS.clear();
            THROWN_BOLTS.clear();
            return;
        }
        long time = minecraft.level.getGameTime();
        THROWN_BOLTS.removeIf(bolt -> time - bolt.startTime > THROWN_BOLT_TICKS || time < bolt.startTime);

        for (Player player : minecraft.level.players()) {
            SpeedsterPower speedster = PlayerPower.find(player, SpeedsterPower.class).orElse(null);
            boolean running = speedster != null && speedster.getStats().isActive();
            updateTrail(TRAILS.computeIfAbsent(player, key -> new ArrayDeque<>()), player.position(), running,
                    speedster == null ? 0 : speedster.getStyle().getTrailTicks());
        }
    }

    private static void updateTrail(Deque<Vec3> trail, Vec3 position, boolean running, int maxLength) {
        Vec3 newest = trail.peekFirst();
        if (newest != null && newest.distanceTo(position) > TELEPORT_DISTANCE) {
            trail.clear();
        }
        if (running && (newest == null || newest.distanceTo(position) > MIN_MOVE)) {
            trail.addFirst(position);
        } else {
            trail.pollLast();
        }
        while (trail.size() > maxLength) {
            trail.removeLast();
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.level == null) {
            return;
        }
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        Painter painter = new Painter(buffers.getBuffer(RenderType.lightning()), pose.last().pose(), event.getCamera().getPosition());
        long time = minecraft.level.getGameTime();
        long shape = time / TICKS_PER_SHAPE;

        for (Player player : minecraft.level.players()) {
            SpeedsterPower speedster = PlayerPower.find(player, SpeedsterPower.class).orElse(null);
            if (speedster == null || player.isSpectator()) {
                continue;
            }
            boolean ownView = player == event.getCamera().getEntity() && !event.getCamera().isDetached();
            Vec3 position = player.getPosition(event.getPartialTick());
            drawTrail(painter, player, speedster.getStyle(), position, shape, ownView);

            SpeedsterStats stats = speedster.getStats();
            boolean vibrating = stats.isActive() || stats.isPhasing() || stats.isBlurring();
            if (vibrating && speedster.getStyle().hasSparks() && !ownView) {
                drawSparks(painter, speedster.getStyle(), position, player.getBbHeight(), new Random(player.getId() * 31L + time));
            }
        }

        for (ThrownBolt bolt : THROWN_BOLTS) {
            double age = (time - bolt.startTime + event.getPartialTick()) / THROWN_BOLT_TICKS;
            drawThrownBolt(painter, bolt, Math.max(0, 1 - age), shape);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void drawTrail(Painter painter, Player player, SpeedsterStyle style, Vec3 position, long shape, boolean ownView) {
        Deque<Vec3> trail = TRAILS.get(player);
        if (trail == null || trail.size() < 2) {
            return;
        }
        for (int bolt = 0; bolt < style.getBolts(); bolt++) {
            Random random = new Random(player.getId() * 7919L + bolt * 104729L + shape);
            Vec3 height = new Vec3(0, player.getBbHeight() * (bolt + 0.6) / (style.getBolts() + 0.2), 0);

            // In first person the newest part would be drawn across the screen, so the trail starts further back.
            Iterator<Vec3> points = trail.iterator();
            Vec3 previous = (ownView ? points.next() : position).add(height);
            int index = 0;
            while (points.hasNext()) {
                Vec3 next = wobble(points.next().add(height), style.getJaggedness() * 0.5, random);
                double strength = 1 - (double) index / trail.size();
                if (!ownView || index > 0) {
                    drawJagged(painter, previous, next, 0.8, style, strength, random);
                }
                previous = next;
                index++;
            }
        }
    }

    /** Short arcs that crawl over the body. */
    private static void drawSparks(Painter painter, SpeedsterStyle style, Vec3 position, double bodyHeight, Random random) {
        for (int i = 0; i < SPARKS; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3 point = position.add(Math.cos(angle) * 0.4, random.nextDouble() * bodyHeight, Math.sin(angle) * 0.4);
            for (int piece = 0; piece < 3; piece++) {
                Vec3 next = wobble(point, 0.2, random);
                painter.line(point, next, style, 0.9);
                point = next;
            }
        }
    }

    private static void drawThrownBolt(Painter painter, ThrownBolt bolt, double strength, long shape) {
        for (int i = 0; i < 3; i++) {
            drawJagged(painter, bolt.from, bolt.to, 1.0, bolt.style, strength, new Random(shape * 31 + i));
        }
    }

    /** Draws a zigzag between two points, broken into pieces of about the given length. */
    private static void drawJagged(Painter painter, Vec3 from, Vec3 to, double pieceLength, SpeedsterStyle style,
                                   double strength, Random random) {
        Vec3 path = to.subtract(from);
        int pieces = Math.max(1, (int) Math.ceil(path.length() / pieceLength));
        Vec3 previous = from;
        for (int i = 1; i <= pieces; i++) {
            Vec3 next = i == pieces ? to : wobble(from.add(path.scale((double) i / pieces)), style.getJaggedness() * 0.4, random);
            painter.line(previous, next, style, strength);
            previous = next;
        }
    }

    private static Vec3 wobble(Vec3 point, double amount, Random random) {
        return point.add((random.nextDouble() - 0.5) * 2 * amount, (random.nextDouble() - 0.5) * 2 * amount,
                (random.nextDouble() - 0.5) * 2 * amount);
    }

    /** Draws glowing lines that always face the camera. */
    private record Painter(VertexConsumer buffer, Matrix4f pose, Vec3 camera) {
        void line(Vec3 from, Vec3 to, SpeedsterStyle style, double strength) {
            Vec3 a = from.subtract(camera);
            Vec3 b = to.subtract(camera);
            Vec3 side = b.subtract(a).cross(a.add(b)).normalize().scale(style.getThickness());
            ribbon(a, b, side.scale(GLOW_WIDTH), style.getColor(), strength * 0.45);
            ribbon(a, b, side.scale(CORE_WIDTH), style.getCoreColor(), strength);
        }

        private void ribbon(Vec3 a, Vec3 b, Vec3 side, int color, double opacity) {
            int alpha = (int) (255 * opacity);
            Vec3[] corners = {a.subtract(side), a.add(side), b.add(side), b.subtract(side)};
            // Drawn in both directions because Minecraft hides the back of a shape.
            for (int i = 0; i < 4; i++) {
                vertex(corners[i], color, alpha);
            }
            for (int i = 3; i >= 0; i--) {
                vertex(corners[i], color, alpha);
            }
        }

        private void vertex(Vec3 point, int color, int alpha) {
            buffer.vertex(pose, (float) point.x, (float) point.y, (float) point.z)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                    .endVertex();
        }
    }

    private LightningRenderer() {}
}
