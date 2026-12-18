package com.yazzooyazoo.cwflash.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.suit.Outfits;
import com.yazzooyazoo.cwflash.suit.SuitStandBlock;
import com.yazzooyazoo.cwflash.suit.SuitStandBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Rotations;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the mannequin on a suit stand and the outfit it wears. The outfit is put on an invisible
 * armour stand, so any armour works, including enchanted pieces and armour from other mods.
 */
public class SuitStandRenderer implements BlockEntityRenderer<SuitStandBlockEntity> {
    public static final ModelLayerLocation MANNEQUIN = new ModelLayerLocation(CWFlash.id("mannequin"), "main");

    private static final ResourceLocation TEXTURE = CWFlash.id("textures/entity/mannequin.png");
    private static final double BASE_HEIGHT = 3.0 / 16;
    private static final float SCALE = 0.8F;
    private static final float ARM_ANGLE = 5;

    private final HumanoidModel<LivingEntity> mannequin;
    @Nullable
    private ArmorStand wearer;

    public SuitStandRenderer(BlockEntityRendererProvider.Context context) {
        mannequin = new HumanoidModel<>(context.bakeLayer(MANNEQUIN));
        mannequin.hat.visible = false;
        mannequin.young = false; // Models are babies until told otherwise.
        mannequin.rightArm.zRot = (float) Math.toRadians(ARM_ANGLE);
        mannequin.leftArm.zRot = (float) Math.toRadians(-ARM_ANGLE);
    }

    /** Slightly smaller than a player, so that the thinnest suit still covers it. */
    static LayerDefinition createMannequin() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(-0.05F), 0), 64, 64);
    }

    @Override
    public void render(SuitStandBlockEntity stand, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, BASE_HEIGHT, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-stand.getBlockState().getValue(SuitStandBlock.FACING).toYRot()));
        pose.scale(SCALE, SCALE, SCALE);
        drawMannequin(pose, buffers, light);
        drawOutfit(stand, partialTick, pose, buffers, light);
        pose.popPose();
    }

    private void drawMannequin(PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        // Minecraft models are built upside down with the neck at 0
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501, 0);
        mannequin.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    private void drawOutfit(SuitStandBlockEntity stand, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (stand.getLevel() == null) {
            return;
        }
        if (wearer == null || wearer.level() != stand.getLevel()) {
            wearer = new ArmorStand(stand.getLevel(), 0, 0, 0);
            wearer.setInvisible(true);
            wearer.setHeadPose(new Rotations(0, 0, 0));
            wearer.setBodyPose(new Rotations(0, 0, 0));
            wearer.setRightArmPose(new Rotations(0, 0, ARM_ANGLE));
            wearer.setLeftArmPose(new Rotations(0, 0, -ARM_ANGLE));
            wearer.setRightLegPose(new Rotations(0, 0, 0));
            wearer.setLeftLegPose(new Rotations(0, 0, 0));
        }
        for (int i = 0; i < Outfits.SLOTS.size(); i++) {
            wearer.setItemSlot(Outfits.SLOTS.get(i), stand.getOutfit().get(i));
        }
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(wearer)
                .render(wearer, 0, partialTick, pose, buffers, light);
    }
}
