package com.yazzooyazoo.cwflash.power;

import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The slot on every player that holds their power. A player has one power at a time, or none.
 * Forge saves this with the player.
 */
@AutoRegisterCapability
public class PlayerPower implements INBTSerializable<CompoundTag> {
    public static final Capability<PlayerPower> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private static final String TYPE_KEY = "Type";
    private static final String DATA_KEY = "Data";

    @Nullable
    private Power power;

    /** Gets the power slot of a player. */
    public static LazyOptional<PlayerPower> get(Player player) {
        return player.getCapability(CAPABILITY);
    }

    /** Gets a player's power if it is the given kind, e.g. {@code find(player, SpeedsterPower.class)}. */
    public static <T extends Power> Optional<T> find(Player player, Class<T> powerClass) {
        return get(player).resolve()
                .map(PlayerPower::getPower)
                .filter(powerClass::isInstance)
                .map(powerClass::cast);
    }

    @Nullable
    public Power getPower() {
        return power;
    }

    /** Gives the player a fresh power, replacing any they had. Use null to remove it. Server only. */
    public void setPower(ServerPlayer player, @Nullable PowerType type) {
        if (power != null) {
            power.onRemoved(player);
        }
        power = type == null ? null : type.create();
        ModNetwork.syncPower(player);
    }

    /** Sends the power to players who can see this one, if it changed since last time. Server only. */
    public void syncIfChanged(ServerPlayer player) {
        if (power != null && power.consumeDirty()) {
            ModNetwork.syncPower(player);
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (power != null) {
            CompoundTag data = new CompoundTag();
            power.save(data);
            tag.putString(TYPE_KEY, ModPowers.registry().getKey(power.getType()).toString());
            tag.put(DATA_KEY, data);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(TYPE_KEY));
        PowerType type = id == null ? null : ModPowers.registry().getValue(id);
        if (type == null) {
            power = null;
            return;
        }
        if (power == null || power.getType() != type) {
            power = type.create();
        }
        power.load(tag.getCompound(DATA_KEY));
    }
}
