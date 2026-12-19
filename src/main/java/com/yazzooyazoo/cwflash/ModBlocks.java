package com.yazzooyazoo.cwflash;

import com.yazzooyazoo.cwflash.resonance.EchoGoggles;
import com.yazzooyazoo.cwflash.resonance.TuningCrystal;
import com.yazzooyazoo.cwflash.stand.BlockSuitStand;
import com.yazzooyazoo.cwflash.stand.TileSuitStand;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Every block and item in the addon, and the creative tab that shows them. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class ModBlocks {
    public static final CreativeTabs TAB = new CreativeTabs(CWFlash.MOD_ID) {
        @Override
        public ItemStack getTabIconItem() {
            return new ItemStack(LAB_SUIT_STAND);
        }
    };

    public static final Block LAB_SUIT_STAND = new BlockSuitStand("lab_suit_stand", MapColor.QUARTZ);
    public static final Block VAULT_SUIT_STAND = new BlockSuitStand("vault_suit_stand", MapColor.BLACK);
    public static final Block[] ALL = {LAB_SUIT_STAND, VAULT_SUIT_STAND};
    public static final Item TUNING_CRYSTAL = new TuningCrystal();
    public static final Item ECHO_GOGGLES = new EchoGoggles();
    public static final Item[] ITEMS = {TUNING_CRYSTAL, ECHO_GOGGLES};

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(ALL);
        GameRegistry.registerTileEntity(TileSuitStand.class, CWFlash.id("suit_stand"));
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : ALL) {
            event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
        event.getRegistry().registerAll(ITEMS);
    }

    private ModBlocks() {}
}
