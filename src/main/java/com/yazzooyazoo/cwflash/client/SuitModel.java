package com.yazzooyazoo.cwflash.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * A suit that hugs the body. Minecraft armour floats up to a whole pixel off the skin, but this sits
 * {@link #TIGHT} pixels off it, with a few raised details such as the belt and cuffs.
 * Suit pictures use the same layout as player skins, with the raised details in the unused corners.
 */
public class SuitModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE = layer("suit_wide");
    public static final ModelLayerLocation SLIM = layer("suit_slim");
    public static final ModelLayerLocation BOOTS = layer("suit_boots");

    private static final float TIGHT = 0.1F;
    /** Where the ring is, in pixels from the neck: the right hand with the arm hanging down. */
    private static final float RING_X = -6;
    private static final float RING_Y = 11;

    private final ModelPart loweredHood;

    private EquipmentSlot slot = EquipmentSlot.CHEST;
    private boolean hoodDown;
    private float size = 1;

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(CWFlash.id(name), "main");
    }

    public SuitModel(ModelPart root) {
        super(root);
        loweredHood = root.getChild("lowered_hood");
    }

    /** One shared set of models, rebuilt whenever resources reload. */
    public record Set(SuitModel wide, SuitModel slim, SuitModel boots) {
        private static Set current;

        static void load(EntityModelSet models) {
            current = new Set(new SuitModel(models.bakeLayer(WIDE)), new SuitModel(models.bakeLayer(SLIM)),
                    new SuitModel(models.bakeLayer(BOOTS)));
        }

        static SuitModel get(EquipmentSlot slot, boolean slimArms) {
            return slot == EquipmentSlot.FEET ? current.boots : slimArms ? current.slim : current.wide;
        }
    }

    /** Sets how the next draw looks. */
    SuitModel prepare(EquipmentSlot slot, boolean hoodDown, float size) {
        this.slot = slot;
        this.hoodDown = hoodDown;
        this.size = size;
        return this;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        if (size <= 0) {
            return;
        }
        pose.pushPose();
        if (size < 1) {
            pose.translate(RING_X / 16, RING_Y / 16, 0);
            pose.scale(size, size, size);
            pose.translate(-RING_X / 16, -RING_Y / 16, 0);
        }
        if (slot == EquipmentSlot.HEAD && hoodDown) {
            loweredHood.copyFrom(body);
            loweredHood.render(pose, buffer, light, overlay, red, green, blue, alpha);
        } else {
            if (slot == EquipmentSlot.LEGS) {
                body.visible = false; // Minecraft leggings cover the waist, but here that belongs to the top.
            }
            super.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha);
        }
        pose.popPose();
    }

    static LayerDefinition createSuit(boolean slimArms) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation tight = new CubeDeformation(TIGHT);

        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.2F)), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, tight)
                // Belt, then emblem
                .texOffs(32, 0).addBox(-4, 10, -2, 8, 2, 4, new CubeDeformation(0.25F, 0, 0.25F))
                .texOffs(56, 0).addBox(-1.5F, 2, -2.3F, 3, 3, 1, CubeDeformation.NONE), PartPose.ZERO);

        // The hood bunched up behind the neck, with a strip over each shoulder
        root.addOrReplaceChild("lowered_hood", CubeListBuilder.create()
                .texOffs(32, 6).addBox(-3.5F, -1.2F, 1.4F, 7, 3, 2, CubeDeformation.NONE)
                .texOffs(50, 6).addBox(-4.2F, -0.6F, -2.2F, 1, 2, 4, CubeDeformation.NONE)
                .texOffs(50, 6).mirror().addBox(3.2F, -0.6F, -2.2F, 1, 2, 4, CubeDeformation.NONE), PartPose.ZERO);

        int armWidth = slimArms ? 3 : 4;
        float rightArmX = slimArms ? -2 : -3;
        CubeDeformation cuff = new CubeDeformation(0.25F, 0, 0.25F);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(rightArmX, -2, -2, armWidth, 12, 4, tight)
                .texOffs(0, 32).addBox(rightArmX, 5, -2, armWidth, 1, 4, cuff)
                .texOffs(32, 32).addBox(rightArmX, -2, -2, armWidth, 3, 4, new CubeDeformation(0.2F)), PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(32, 48).addBox(-1, -2, -2, armWidth, 12, 4, tight)
                .texOffs(16, 32).addBox(-1, 5, -2, armWidth, 1, 4, cuff)
                .texOffs(48, 32).addBox(-1, -2, -2, armWidth, 3, 4, new CubeDeformation(0.2F)), PartPose.offset(5, 2, 0));

        addLegs(root, tight, false);
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition createBoots() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String unused : new String[] {"head", "hat", "body", "right_arm", "left_arm", "lowered_hood"}) {
            root.addOrReplaceChild(unused, CubeListBuilder.create(), PartPose.ZERO);
        }
        addLegs(root, new CubeDeformation(0.2F), true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addLegs(PartDefinition root, CubeDeformation size, boolean cuffs) {
        CubeListBuilder right = CubeListBuilder.create().texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4, size);
        CubeListBuilder left = CubeListBuilder.create().texOffs(16, 48).addBox(-2, 0, -2, 4, 12, 4, size);
        if (cuffs) {
            CubeDeformation cuff = new CubeDeformation(0.3F, 0, 0.3F);
            right.texOffs(0, 32).addBox(-2, 5, -2, 4, 1, 4, cuff);
            left.texOffs(16, 32).addBox(-2, 5, -2, 4, 1, 4, cuff);
        }
        root.addOrReplaceChild("right_leg", right, PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("left_leg", left, PartPose.offset(1.9F, 12, 0));
    }
}
