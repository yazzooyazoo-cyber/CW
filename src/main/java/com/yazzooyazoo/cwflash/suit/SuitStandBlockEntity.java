package com.yazzooyazoo.cwflash.suit;

import com.yazzooyazoo.cwflash.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Remembers which outfit is on a suit stand. */
public class SuitStandBlockEntity extends BlockEntity {
    private NonNullList<ItemStack> outfit = Outfits.empty();

    public SuitStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SUIT_STAND_ENTITY.get(), pos, state);
    }

    /** The outfit itself, not a copy. Call {@link #contentsChanged} after changing it. */
    public NonNullList<ItemStack> getOutfit() {
        return outfit;
    }

    public void setOutfit(NonNullList<ItemStack> outfit) {
        this.outfit = outfit;
        contentsChanged();
    }

    /** Saves the stand and shows the change to nearby players. */
    public void contentsChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, outfit);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        outfit = Outfits.empty();
        ContainerHelper.loadAllItems(tag, outfit);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The mannequin is taller than one block, so it must not vanish when only its head is in view. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition, worldPosition.offset(1, 2, 1));
    }
}
