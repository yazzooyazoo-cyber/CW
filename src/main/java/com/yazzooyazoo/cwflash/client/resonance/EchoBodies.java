package com.yazzooyazoo.cwflash.client.resonance;

import com.mojang.authlib.GameProfile;
import com.yazzooyazoo.cwflash.resonance.EchoBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Copies of players and mobs. They are never added to the world, only drawn, and walk smoothly between updates. */
final class EchoBodies {
    private static final class Copy {
        Entity entity;
        Vec3d goal;
        Vec3d pos;
        Vec3d lastPos;
        float goalYaw;
        int ticksToGoal;
    }

    private final Map<Integer, Copy> copies = new HashMap<>();

    /** Shows exactly these bodies. Their offsets are from the origin, and they take this long to get there. */
    void set(List<EchoBody> bodies, Vec3d origin, int ticks) {
        Map<Integer, Copy> old = new HashMap<>(copies);
        copies.clear();
        for (EchoBody body : bodies) {
            Copy copy = old.get(body.entityId);
            Vec3d place = origin.add(body.offset);
            if (copy == null || copy.pos.squareDistanceTo(place) > 64) {
                copy = make(body, place);
            }
            if (copy != null) {
                copy.goal = place;
                copy.goalYaw = body.yaw;
                copy.ticksToGoal = ticks;
                copies.put(body.entityId, copy);
            }
        }
    }

    private static Copy make(EchoBody body, Vec3d place) {
        World world = Minecraft.getMinecraft().world;
        Copy copy = new Copy();
        copy.entity = body.player == null ? EntityList.createEntityByIDFromName(new ResourceLocation(body.type), world)
                : new EntityOtherPlayerMP(world, new GameProfile(body.player, body.type));
        if (copy.entity == null) {
            return null;
        }
        copy.pos = copy.lastPos = place;
        turn(copy.entity, body.yaw);
        turn(copy.entity, body.yaw);
        return copy;
    }

    private static void turn(Entity entity, float yaw) {
        entity.prevRotationYaw = entity.rotationYaw;
        entity.rotationYaw = yaw;
        if (entity instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) entity;
            living.prevRotationYawHead = living.rotationYawHead;
            living.prevRenderYawOffset = living.renderYawOffset;
        }
        entity.setRotationYawHead(yaw);
        entity.setRenderYawOffset(yaw);
    }

    void tick() {
        for (Copy copy : copies.values()) {
            copy.lastPos = copy.pos;
            float turned = copy.entity.rotationYaw;
            if (copy.ticksToGoal > 0) {
                copy.pos = copy.pos.add(copy.goal.subtract(copy.pos).scale(1.0 / copy.ticksToGoal));
                turned += MathHelper.wrapDegrees(copy.goalYaw - turned) / copy.ticksToGoal;
                copy.ticksToGoal--;
            }
            turn(copy.entity, turned);
            copy.entity.ticksExisted++;
            if (copy.entity instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) copy.entity;
                Vec3d step = copy.pos.subtract(copy.lastPos);
                float speed = Math.min(1, MathHelper.sqrt(step.x * step.x + step.z * step.z) * 4);
                living.prevLimbSwingAmount = living.limbSwingAmount;
                living.limbSwingAmount += (speed - living.limbSwingAmount) * 0.4F;
                living.limbSwing += living.limbSwingAmount;
            }
        }
    }

    /** Where a body is right now, or null. */
    Vec3d find(int entityId, float partialTicks) {
        Copy copy = copies.get(entityId);
        return copy == null ? null : between(copy, partialTicks);
    }

    private static Vec3d between(Copy copy, float partialTicks) {
        return copy.lastPos.add(copy.pos.subtract(copy.lastPos).scale(partialTicks));
    }

    /** Draws them where the origin is at the current place. */
    void draw(Vec3d origin, float partialTicks, int light) {
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        boolean shadows = manager.isRenderShadow();
        manager.setRenderShadow(false);
        Minecraft.getMinecraft().entityRenderer.enableLightmap();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light * 16, 0);
        for (Copy copy : copies.values()) {
            Vec3d pos = between(copy, partialTicks).subtract(origin);
            manager.renderEntity(copy.entity, pos.x, pos.y, pos.z, copy.entity.rotationYaw, partialTicks, false);
        }
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        Minecraft.getMinecraft().entityRenderer.disableLightmap();
        manager.setRenderShadow(shadows);
    }
}
