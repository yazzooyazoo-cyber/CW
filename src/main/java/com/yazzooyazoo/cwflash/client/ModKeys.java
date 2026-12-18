package com.yazzooyazoo.cwflash.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.yazzooyazoo.cwflash.power.PowerInput;
import com.yazzooyazoo.cwflash.suit.SuitAction;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/** Default keys for each power input. Players can change them in Options, Controls. */
public final class ModKeys {
    public static final Map<PowerInput, KeyMapping> KEYS = Map.of(
            PowerInput.TOGGLE, key("toggle", GLFW.GLFW_KEY_V),
            PowerInput.UP, key("up", GLFW.GLFW_KEY_G),
            PowerInput.DOWN, key("down", GLFW.GLFW_KEY_B),
            PowerInput.ABILITY_1, key("ability_1", GLFW.GLFW_KEY_R),
            PowerInput.ABILITY_2, key("ability_2", GLFW.GLFW_KEY_H),
            PowerInput.ABILITY_3, key("ability_3", GLFW.GLFW_KEY_N));

    /** Opens the customise screen. Handled on the client, so it is not a power input. */
    public static final KeyMapping CUSTOMISE = key("customise", GLFW.GLFW_KEY_K);

    public static final Map<SuitAction, KeyMapping> SUIT_KEYS = Map.of(
            SuitAction.TOGGLE_SUIT, key("suit", GLFW.GLFW_KEY_J),
            SuitAction.TOGGLE_HOOD, key("hood", GLFW.GLFW_KEY_U));

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping("key.cwflash." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, defaultKey, "key.categories.cwflash");
    }

    private ModKeys() {}
}
