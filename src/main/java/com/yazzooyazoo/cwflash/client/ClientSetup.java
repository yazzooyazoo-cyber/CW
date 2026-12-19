package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModBlocks;
import com.yazzooyazoo.cwflash.client.resonance.BreachRenderer;
import com.yazzooyazoo.cwflash.network.KeyMessage;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.resonance.breach.EntityBreach;
import com.yazzooyazoo.cwflash.stand.TileSuitStand;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

/** Pictures, keys and special drawing for the player's own game. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Side.CLIENT)
public final class ClientSetup {
    private static final KeyBinding HOOD = key("hood", Keyboard.KEY_U);
    private static final KeyBinding BLUR = key("blur", Keyboard.KEY_H);

    private static KeyBinding key(String name, int defaultKey) {
        return new KeyBinding("key.cwflash." + name, KeyConflictContext.IN_GAME, defaultKey, "key.categories.cwflash");
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (Block block : ModBlocks.ALL) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0,
                    new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }
        for (Item item : ModBlocks.ITEMS) {
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
        ClientRegistry.bindTileEntitySpecialRenderer(TileSuitStand.class, new SuitStandRenderer());
        RenderingRegistry.registerEntityRenderingHandler(EntityBreach.class, BreachRenderer::new);
        ClientRegistry.registerKeyBinding(HOOD);
        ClientRegistry.registerKeyBinding(BLUR);
    }

    @SubscribeEvent
    public static void sendKeyPresses(InputEvent.KeyInputEvent event) {
        while (HOOD.isPressed()) {
            ModNetwork.sendKey(KeyMessage.Key.HOOD);
        }
        while (BLUR.isPressed()) {
            ModNetwork.sendKey(KeyMessage.Key.BLUR);
        }
    }

    private ClientSetup() {}
}
