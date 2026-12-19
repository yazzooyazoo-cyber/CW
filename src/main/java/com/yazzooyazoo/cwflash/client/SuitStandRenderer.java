package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.stand.BlockSuitStand;
import com.yazzooyazoo.cwflash.stand.Outfits;
import com.yazzooyazoo.cwflash.stand.TileSuitStand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Rotations;

/**
 * Draws the mannequin on a suit stand and the outfit it wears. The outfit is put on an invisible
 * armour stand, so suits are drawn by whichever mod they come from, exactly as they look on a player.
 */
public class SuitStandRenderer extends TileEntitySpecialRenderer<TileSuitStand> {
    private static final ResourceLocation TEXTURE = CWFlash.id("textures/entity/mannequin.png");
    private static final double BASE_HEIGHT = 3.0 / 16;
    private static final float SCALE = 0.8F;
    private static final float ARM_ANGLE = 5;

    private final ModelBiped mannequin = new ModelBiped(-0.05F, 0, 64, 64);
    private EntityArmorStand wearer;

    public SuitStandRenderer() {
        mannequin.bipedHeadwear.showModel = false;
        mannequin.bipedRightArm.rotateAngleZ = (float) Math.toRadians(ARM_ANGLE);
        mannequin.bipedLeftArm.rotateAngleZ = (float) Math.toRadians(-ARM_ANGLE);
    }

    @Override
    public void render(TileSuitStand stand, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        IBlockState state = stand.getWorld().getBlockState(stand.getPos());
        if (!(state.getBlock() instanceof BlockSuitStand)) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + BASE_HEIGHT, z + 0.5);
        GlStateManager.rotate(-state.getValue(BlockSuitStand.FACING).getHorizontalAngle(), 0, 1, 0);
        GlStateManager.scale(SCALE, SCALE, SCALE);
        drawMannequin();
        drawOutfit(stand, partialTicks);
        GlStateManager.popMatrix();
    }

    private void drawMannequin() {
        bindTexture(TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        // Minecraft models are built upside down with the neck at 0
        GlStateManager.rotate(180, 0, 1, 0);
        GlStateManager.scale(-1, -1, 1);
        GlStateManager.translate(0, -1.501F, 0);
        GlStateManager.color(1, 1, 1, 1);
        float size = 1 / 16F;
        mannequin.bipedHead.render(size);
        mannequin.bipedBody.render(size);
        mannequin.bipedRightArm.render(size);
        mannequin.bipedLeftArm.render(size);
        mannequin.bipedRightLeg.render(size);
        mannequin.bipedLeftLeg.render(size);
        GlStateManager.popMatrix();
    }

    private void drawOutfit(TileSuitStand stand, float partialTicks) {
        if (wearer == null || wearer.world != stand.getWorld()) {
            wearer = new EntityArmorStand(stand.getWorld());
            wearer.setInvisible(true);
            wearer.setHeadRotation(new Rotations(0, 0, 0));
            wearer.setBodyRotation(new Rotations(0, 0, 0));
            wearer.setRightArmRotation(new Rotations(0, 0, ARM_ANGLE));
            wearer.setLeftArmRotation(new Rotations(0, 0, -ARM_ANGLE));
            wearer.setRightLegRotation(new Rotations(0, 0, 0));
            wearer.setLeftLegRotation(new Rotations(0, 0, 0));
        }
        for (int i = 0; i < Outfits.SLOTS.length; i++) {
            wearer.setItemStackToSlot(Outfits.SLOTS[i], stand.getOutfit().get(i));
        }
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        boolean shadows = manager.isRenderShadow();
        manager.setRenderShadow(false);
        manager.renderEntity(wearer, 0, 0, 0, 0, partialTicks, false);
        manager.setRenderShadow(shadows);
    }
}
