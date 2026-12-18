package com.yazzooyazoo.cwflash.power;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Connects {@link PlayerPower} to a player so Forge can find, save and load it. */
public class PlayerPowerProvider implements ICapabilitySerializable<CompoundTag> {
    private final PlayerPower playerPower = new PlayerPower();
    private final LazyOptional<PlayerPower> optional = LazyOptional.of(() -> playerPower);

    @Override
    @NotNull
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return PlayerPower.CAPABILITY.orEmpty(capability, optional);
    }

    @Override
    public CompoundTag serializeNBT() {
        return playerPower.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        playerPower.deserializeNBT(tag);
    }
}
