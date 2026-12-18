package com.yazzooyazoo.cwflash.power;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** The list of every power in the mod. Add new metahumans here. */
public final class ModPowers {
    public static final ResourceKey<Registry<PowerType>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(CWFlash.id("power"));

    private static final DeferredRegister<PowerType> POWERS =
            DeferredRegister.create(REGISTRY_KEY, CWFlash.MOD_ID);
    private static final Supplier<IForgeRegistry<PowerType>> REGISTRY =
            POWERS.makeRegistry(RegistryBuilder::new);

    public static final RegistryObject<PowerType> SPEEDSTER =
            POWERS.register("speedster", () -> new PowerType(SpeedsterPower::new));

    public static IForgeRegistry<PowerType> registry() {
        return REGISTRY.get();
    }

    public static void register(IEventBus modBus) {
        POWERS.register(modBus);
    }

    private ModPowers() {}
}
