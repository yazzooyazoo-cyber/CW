package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.UUID;

/**
 * Remembers who things came from. Each player keeps the last owner of each kind of item they picked up.
 * It is saved with the player and not on the items, so items still stack.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
final class Imprints {
    private static final String KEY = "CWFlashImprints";

    /** Who an item came from: either a player or a kind of mob. */
    static final class Owner {
        final UUID player;
        final String name;
        final ResourceLocation mob;

        private Owner(NBTTagCompound tag) {
            player = tag.hasUniqueId("Player") ? tag.getUniqueId("Player") : null;
            name = tag.getString("Name");
            mob = player == null ? new ResourceLocation(tag.getString("Mob")) : null;
        }
    }

    static Owner of(EntityPlayer player, ItemStack stack) {
        NBTTagCompound imprints = saved(player).getCompoundTag(KEY);
        String item = stack.getItem().getRegistryName().toString();
        return imprints.hasKey(item) ? new Owner(imprints.getCompoundTag(item)) : null;
    }

    /** The part of a player's data that is kept when they die. */
    private static NBTTagCompound saved(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void leaveOnThrown(ItemTossEvent event) {
        leave(event.getEntityItem(), event.getPlayer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void leaveOnDrops(LivingDropsEvent event) {
        for (EntityItem drop : event.getDrops()) {
            leave(drop, event.getEntity());
        }
    }

    private static void leave(EntityItem item, Entity owner) {
        NBTTagCompound tag = new NBTTagCompound();
        if (owner instanceof EntityPlayer) {
            tag.setUniqueId("Player", owner.getUniqueID());
            tag.setString("Name", owner.getName());
        } else if (EntityList.getKey(owner) != null) {
            tag.setString("Mob", EntityList.getKey(owner).toString());
        } else {
            return;
        }
        item.getEntityData().setTag(KEY, tag);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pickUp(EntityItemPickupEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        NBTTagCompound tag = event.getItem().getEntityData().getCompoundTag(KEY);
        if (player.world.isRemote || tag.hasNoTags() || tag.hasUniqueId("Player") && tag.getUniqueId("Player").equals(player.getUniqueID())) {
            return;
        }
        NBTTagCompound saved = saved(player);
        NBTTagCompound imprints = saved.getCompoundTag(KEY);
        imprints.setTag(event.getItem().getItem().getItem().getRegistryName().toString(), tag.copy());
        saved.setTag(KEY, imprints);
    }

    private Imprints() {}
}
