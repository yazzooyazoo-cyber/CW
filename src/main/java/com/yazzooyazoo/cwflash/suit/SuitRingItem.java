package com.yazzooyazoo.cwflash.suit;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A ring that a whole suit shrinks into. */
public class SuitRingItem extends Item {
    private static final String OUTFIT_KEY = "Outfit";
    private static final int EMPTY_COLOR = 0x5A5F68;

    public SuitRingItem(Properties properties) {
        super(properties);
    }

    /** A copy of what is inside. Use {@link #setOutfit} to change it. */
    public static NonNullList<ItemStack> getOutfit(ItemStack ring) {
        NonNullList<ItemStack> outfit = Outfits.empty();
        if (ring.getTag() != null) {
            ContainerHelper.loadAllItems(ring.getTag().getCompound(OUTFIT_KEY), outfit);
        }
        return outfit;
    }

    public static void setOutfit(ItemStack ring, NonNullList<ItemStack> outfit) {
        if (outfit.stream().allMatch(ItemStack::isEmpty)) {
            ring.removeTagKey(OUTFIT_KEY);
        } else {
            ring.getOrCreateTag().put(OUTFIT_KEY, ContainerHelper.saveAllItems(new CompoundTag(), outfit));
        }
    }

    /** The gem glows in the colour of the suit inside. */
    public static int getGemColor(ItemStack ring) {
        for (ItemStack piece : getOutfit(ring)) {
            if (piece.getItem() instanceof SuitArmorItem armor) {
                return armor.getSuit().ringColor;
            }
        }
        return EMPTY_COLOR;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            SuitControls.toggleSuit(serverPlayer);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        boolean empty = true;
        for (ItemStack piece : getOutfit(stack)) {
            if (!piece.isEmpty()) {
                tooltip.add(piece.getHoverName().copy().withStyle(ChatFormatting.GRAY));
                empty = false;
            }
        }
        if (empty) {
            tooltip.add(Component.translatable("item.cwflash.suit_ring.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
