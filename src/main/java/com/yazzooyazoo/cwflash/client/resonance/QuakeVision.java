package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.resonance.AbilityQuake;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The ground jumping up in a ring that gets wider. Only copies of the blocks move, the real ones stay where they are. */
class QuakeVision extends Visions.Vision {
    private static final float JUMP_TICKS = 7;
    private static final float HIGHEST = 0.55F;
    private static final int SEARCH = 3;

    private final BlockPos center;
    /** The ground at each distance from the middle. */
    private final List<EchoBlocks> rings = new ArrayList<>();

    QuakeVision(Vec3d middle, float range) {
        super((int) (range / AbilityQuake.BLOCKS_PER_TICK + JUMP_TICKS) + 1);
        center = new BlockPos(middle.addVector(0, 0.1, 0));
        WorldClient world = Minecraft.getMinecraft().world;
        int reach = MathHelper.ceil(range);
        List<Set<BlockPos>> ground = new ArrayList<>();
        for (int i = 0; i <= reach; i++) {
            ground.add(new HashSet<>());
        }
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int distance = Math.round(MathHelper.sqrt(x * x + z * z));
                BlockPos top = distance > reach ? null : findGround(world, x, z);
                if (top != null) {
                    ground.get(distance).add(top);
                }
            }
        }
        for (Set<BlockPos> ring : ground) {
            rings.add(new EchoBlocks(ring, pos -> ring.contains(pos) ? world.getBlockState(center.add(pos)) : null,
                    pos -> world.getCombinedLight(center.add(pos).up(), 0)));
        }
    }

    /** The top block near the height of the quake, relative to its middle, or null. */
    private BlockPos findGround(WorldClient world, int x, int z) {
        for (int y = SEARCH; y >= -SEARCH; y--) {
            BlockPos pos = center.add(x, y, z);
            IBlockState state = world.getBlockState(pos);
            if (state.isFullCube() && !world.getBlockState(pos.up()).isFullCube()) {
                return new BlockPos(x, y, z);
            }
        }
        return null;
    }

    @Override
    void draw(float age, float partialTicks) {
        Visions.moveTo(new Vec3d(center));
        for (int distance = 0; distance < rings.size(); distance++) {
            float since = age - distance / AbilityQuake.BLOCKS_PER_TICK;
            if (since > 0 && since < JUMP_TICKS) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0, HIGHEST * MathHelper.sin((float) Math.PI * since / JUMP_TICKS), 0);
                rings.get(distance).draw();
                GlStateManager.popMatrix();
            }
        }
    }

    @Override
    void end() {
        rings.forEach(EchoBlocks::free);
        rings.clear();
    }
}
