package com.yazzooyazoo.cwflash.power;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;

import java.util.function.Function;

/**
 * One kind of metahuman power, such as "speedster". There is a single PowerType per kind,
 * registered in {@link ModPowers}. Each player who has it gets their own {@link Power}.
 */
public class PowerType {
    private final Function<PowerType, Power> factory;

    public PowerType(Function<PowerType, Power> factory) {
        this.factory = factory;
    }

    public Power create() {
        return factory.apply(this);
    }

    public Component getDisplayName() {
        return Component.translatable(Util.makeDescriptionId("power", ModPowers.registry().getKey(this)));
    }
}
