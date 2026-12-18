package com.yazzooyazoo.cwflash;

import com.yazzooyazoo.cwflash.suit.Suit;
import com.yazzooyazoo.cwflash.suit.SuitArmorItem;
import com.yazzooyazoo.cwflash.suit.SuitRingItem;
import com.yazzooyazoo.cwflash.suit.SuitStandBlock;
import com.yazzooyazoo.cwflash.suit.SuitStandBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/** Every item and block in the mod, and the creative tab that shows them. */
public final class ModContent {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CWFlash.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, CWFlash.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CWFlash.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CWFlash.MOD_ID);

    public static final RegistryObject<Item> SUIT_RING = ITEMS.register("suit_ring",
            () -> new SuitRingItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final Map<Suit, Map<ArmorItem.Type, RegistryObject<Item>>> SUITS = registerSuits();

    public static final RegistryObject<Block> LAB_SUIT_STAND = registerStand("lab_suit_stand", MapColor.QUARTZ);
    public static final RegistryObject<Block> VAULT_SUIT_STAND = registerStand("vault_suit_stand", MapColor.COLOR_BLACK);

    public static final RegistryObject<BlockEntityType<SuitStandBlockEntity>> SUIT_STAND_ENTITY =
            BLOCK_ENTITIES.register("suit_stand", () -> BlockEntityType.Builder
                    .of(SuitStandBlockEntity::new, LAB_SUIT_STAND.get(), VAULT_SUIT_STAND.get()).build(null));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.cwflash"))
                .icon(() -> new ItemStack(SUIT_RING.get()))
                .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                .build());
    }

    private static Map<Suit, Map<ArmorItem.Type, RegistryObject<Item>>> registerSuits() {
        Map<Suit, Map<ArmorItem.Type, RegistryObject<Item>>> suits = new EnumMap<>(Suit.class);
        for (Suit suit : Suit.values()) {
            Map<ArmorItem.Type, RegistryObject<Item>> pieces = new EnumMap<>(ArmorItem.Type.class);
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                String name = suit.id + switch (type) {
                    case HELMET -> "_cowl";
                    case CHESTPLATE -> "_top";
                    case LEGGINGS -> "_trousers";
                    case BOOTS -> "_boots";
                };
                pieces.put(type, ITEMS.register(name, () -> new SuitArmorItem(suit, type, new Item.Properties())));
            }
            suits.put(suit, pieces);
        }
        return suits;
    }

    private static RegistryObject<Block> registerStand(String name, MapColor color) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new SuitStandBlock(BlockBehaviour.Properties.of()
                .mapColor(color).strength(2.5F).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 10)));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
    }

    private ModContent() {}
}
