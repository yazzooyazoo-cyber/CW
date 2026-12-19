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
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Still copies of players and mobs. They are never added to the world, only drawn. */
final class EchoBodies {
    private final List<EchoBody> bodies = new ArrayList<>();
    private final List<Entity> copies = new ArrayList<>();

    void add(EchoBody body) {
        World world = Minecraft.getMinecraft().world;
        Entity copy = body.player == null ? EntityList.createEntityByIDFromName(new ResourceLocation(body.type), world)
                : new EntityOtherPlayerMP(world, new GameProfile(body.player, body.type));
        if (copy == null) {
            return;
        }
        copy.rotationYaw = copy.prevRotationYaw = body.yaw;
        copy.setRotationYawHead(body.yaw);
        copy.setRenderYawOffset(body.yaw);
        if (copy instanceof EntityLivingBase) {
            ((EntityLivingBase) copy).prevRotationYawHead = body.yaw;
            ((EntityLivingBase) copy).prevRenderYawOffset = body.yaw;
        }
        bodies.add(body);
        copies.add(copy);
    }

    void draw() {
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        boolean shadows = manager.isRenderShadow();
        manager.setRenderShadow(false);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        for (int i = 0; i < copies.size(); i++) {
            EchoBody body = bodies.get(i);
            manager.renderEntity(copies.get(i), body.offset.x, body.offset.y, body.offset.z, body.yaw, 1, false);
        }
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        manager.setRenderShadow(shadows);
    }
}
