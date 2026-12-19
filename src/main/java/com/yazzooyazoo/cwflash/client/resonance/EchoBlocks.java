package com.yazzooyazoo.cwflash.client.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Blocks that aren't really in the world, drawn once and kept on the graphics card until they are no longer needed. */
final class EchoBlocks implements IBlockAccess {
    private final Function<BlockPos, IBlockState> blocks;
    private final ToIntFunction<BlockPos> light;
    private final int list = GLAllocation.generateDisplayLists(1);

    /** The first function gives the block at each place, or null for none. The second gives how much light it gets. */
    EchoBlocks(Iterable<BlockPos> places, Function<BlockPos, IBlockState> blocks, ToIntFunction<BlockPos> light) {
        this.blocks = blocks;
        this.light = light;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        GlStateManager.glNewList(list, GL11.GL_COMPILE);
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        try {
            for (BlockPos pos : places) {
                drawBlock(pos, buffer);
            }
        } finally {
            Tessellator.getInstance().draw();
            GlStateManager.glEndList();
        }
    }

    /** Blocks that are all lit the same, from 0 to 15. */
    static EchoBlocks evenlyLit(Iterable<BlockPos> places, Function<BlockPos, IBlockState> blocks, int light) {
        return new EchoBlocks(places, blocks, pos -> light << 4);
    }

    private void drawBlock(BlockPos pos, BufferBuilder buffer) {
        IBlockState state = getBlockState(pos);
        if (state.getBlock() == Blocks.AIR) {
            return;
        }
        try {
            Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlock(state, pos, this, buffer);
        } catch (RuntimeException problem) {
            // Blocks from other mods may not work outside a real world. The vision just leaves them out
            LogManager.getLogger(CWFlash.MOD_ID).debug("Could not draw {} in a vision", state, problem);
        }
    }

    void draw() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Minecraft.getMinecraft().entityRenderer.enableLightmap();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.enableAlpha();
        GlStateManager.callList(list);
        GlStateManager.resetColor();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        Minecraft.getMinecraft().entityRenderer.disableLightmap();
    }

    void free() {
        GLAllocation.deleteDisplayLists(list);
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        IBlockState state = blocks.apply(pos);
        if (state == null) {
            return Blocks.AIR.getDefaultState();
        }
        // Chests, beds and the like are normally drawn in a special way, so something simple takes their place
        if (state.getRenderType() == EnumBlockRenderType.ENTITYBLOCK_ANIMATED) {
            return state.getBlock() instanceof BlockBed ? Blocks.PURPUR_SLAB.getDefaultState() : Blocks.PLANKS.getDefaultState();
        }
        return state;
    }

    @Nullable
    @Override
    public TileEntity getTileEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue) {
        return light.applyAsInt(pos);
    }

    @Override
    public boolean isAirBlock(BlockPos pos) {
        return getBlockState(pos).getBlock() == Blocks.AIR;
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return Biomes.PLAINS;
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing direction) {
        return 0;
    }

    @Override
    public WorldType getWorldType() {
        return WorldType.DEFAULT;
    }

    @Override
    public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean outside) {
        IBlockState state = getBlockState(pos);
        Block block = state.getBlock();
        return block == Blocks.AIR ? outside : block.isSideSolid(state, this, pos, side);
    }
}
