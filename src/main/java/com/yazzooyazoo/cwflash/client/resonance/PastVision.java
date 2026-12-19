package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.resonance.Moment;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ghosts of what happened here: blocks that were broken or blown up are back for a moment, placed ones are outlined,
 * and those who died stand where they fell.
 */
class PastVision extends Visions.Vision {
    static final int LIFETIME = 12 * 20;
    private static final float FADE_TICKS = 15;

    /** Drawing blocks far from the world's middle loses precision, so they are kept close to this corner. */
    private final BlockPos corner;
    private final Map<BlockPos, IBlockState> gone = new HashMap<>();
    private final Map<BlockPos, Integer> outlines = new HashMap<>();
    private final EchoBlocks blocks;

    private static final class Fallen {
        final Vec3d place;
        final EchoBodies body = new EchoBodies();

        Fallen(Moment moment) {
            place = new Vec3d(moment.pos).addVector(0.5, 0, 0.5);
            body.set(Collections.singletonList(moment.body), Vec3d.ZERO, 0);
        }
    }

    private final List<Fallen> fallen = new ArrayList<>();

    /** The moments come newest first. The newest one at each place is shown. */
    PastVision(List<Moment> moments) {
        super(LIFETIME);
        corner = moments.get(0).pos;
        for (Moment moment : moments) {
            BlockPos pos = moment.pos.subtract(corner);
            if (moment.kind == Moment.Kind.DIED) {
                fallen.add(new Fallen(moment));
            } else if (!outlines.containsKey(pos)) {
                outlines.put(pos, moment.kind == Moment.Kind.PLACED ? Visions.GOLD : Visions.VIOLET);
                if (moment.kind != Moment.Kind.PLACED) {
                    gone.put(pos, moment.state);
                }
            }
        }
        blocks = EchoBlocks.evenlyLit(gone.keySet(), gone::get, 15);
    }

    @Override
    void draw(float age, float partialTicks) {
        float fade = MathHelper.clamp(Math.min(age, LIFETIME - age) / FADE_TICKS, 0, 1);
        GlStateManager.pushMatrix();
        Visions.moveTo(new Vec3d(corner));
        GlStateManager.enableBlend();
        GL14.glBlendColor(1, 1, 1, fade * (0.6F + 0.15F * MathHelper.sin(age * 0.4F)));
        GlStateManager.blendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
        GlStateManager.doPolygonOffset(-1, -1);
        GlStateManager.enablePolygonOffset();
        blocks.draw();
        GlStateManager.disablePolygonOffset();
        GlStateManager.disableBlend();

        Glow.begin();
        outlines.forEach((pos, color) -> Glow.boxOutline(new AxisAlignedBB(pos).grow(0.004), color, fade * 0.8F, 2));
        Glow.end();
        GlStateManager.popMatrix();

        for (Fallen body : fallen) {
            GlStateManager.pushMatrix();
            Visions.moveTo(body.place);
            body.body.draw(Vec3d.ZERO, partialTicks, 15);
            GlStateManager.popMatrix();
        }
    }

    @Override
    void end() {
        blocks.free();
    }
}
