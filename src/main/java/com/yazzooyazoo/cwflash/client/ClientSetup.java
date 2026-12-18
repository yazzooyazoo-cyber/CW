package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModContent;
import com.yazzooyazoo.cwflash.suit.SuitRingItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registers keys and HUD elements while the game starts up. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        ModKeys.KEYS.values().forEach(event::register);
        event.register(ModKeys.CUSTOMISE);
        ModKeys.SUIT_KEYS.values().forEach(event::register);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("speedster", new SpeedsterHud());
    }

    @SubscribeEvent
    public static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SuitModel.WIDE, () -> SuitModel.createSuit(false));
        event.registerLayerDefinition(SuitModel.SLIM, () -> SuitModel.createSuit(true));
        event.registerLayerDefinition(SuitModel.BOOTS, SuitModel::createBoots);
        event.registerLayerDefinition(SuitStandRenderer.MANNEQUIN, SuitStandRenderer::createMannequin);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.SUIT_STAND_ENTITY.get(), SuitStandRenderer::new);
    }

    /** Runs each time resources load, once the model shapes are ready. */
    @SubscribeEvent
    public static void loadSuitModels(EntityRenderersEvent.AddLayers event) {
        SuitModel.Set.load(event.getEntityModels());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 1 ? SuitRingItem.getGemColor(stack) : 0xFFFFFF, ModContent.SUIT_RING.get());
    }

    private ClientSetup() {}
}
