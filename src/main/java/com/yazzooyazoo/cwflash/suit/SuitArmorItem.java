package com.yazzooyazoo.cwflash.suit;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.client.SuitArmorExtensions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** One piece of a suit. It is normal armour, but drawn with a close-fitting model. */
public class SuitArmorItem extends ArmorItem {
    private static final String HOOD_DOWN_KEY = "HoodDown";

    private final Suit suit;

    public SuitArmorItem(Suit suit, Type type, Properties properties) {
        super(SuitMaterial.INSTANCE, type, properties);
        this.suit = suit;
    }

    public Suit getSuit() {
        return suit;
    }

    public static boolean isSuit(ItemStack stack) {
        return stack.getItem() instanceof SuitArmorItem;
    }

    public static boolean isHoodDown(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(HOOD_DOWN_KEY);
    }

    public static void setHoodDown(ItemStack stack, boolean down) {
        if (down) {
            stack.getOrCreateTag().putBoolean(HOOD_DOWN_KEY, true);
        } else {
            stack.removeTagKey(HOOD_DOWN_KEY);
        }
    }

    /** Boots have their own picture so that they can sit over the trousers. */
    public static String texture(Suit suit, EquipmentSlot slot) {
        return CWFlash.MOD_ID + ":textures/models/suit/" + suit.id + (slot == EquipmentSlot.FEET ? "_boots" : "") + ".png";
    }

    @Override
    @Nullable
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return texture(suit, slot);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new SuitArmorExtensions());
    }
}
