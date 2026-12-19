package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModBlocks;
import com.yazzooyazoo.cwflash.client.resonance.EchoGogglesModel;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Goggles with tuned crystal in both lenses. For someone with Resonance they make visions move, show where others have
 * walked and let breaches be seen through walls. For anyone else they just look good.
 */
public class EchoGoggles extends ItemArmor {
    private static final int LINES = 3;
    private static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial("CWFLASH_ECHO_GOGGLES", CWFlash.MOD_ID + ":echo_lens",
            20, new int[] {0, 0, 0, 1}, 15, SoundEvents.ITEM_ARMOR_EQUIP_GOLD, 0);

    public EchoGoggles() {
        super(MATERIAL, 0, EntityEquipmentSlot.HEAD);
        // The id is from when they were a single lens. It stays the same so that nobody loses theirs
        setRegistryName(CWFlash.id("echo_lens"));
        setUnlocalizedName(CWFlash.MOD_ID + ".echo_lens");
        setCreativeTab(ModBlocks.TAB);
    }

    /** Whether someone who can use them is wearing them. */
    public static boolean isWornBy(EntityLivingBase entity) {
        return entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() instanceof EchoGoggles && Resonance.has(entity);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        return CWFlash.MOD_ID + ":textures/entity/echo_goggles.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase wearer, ItemStack stack, EntityEquipmentSlot slot, ModelBiped normal) {
        return EchoGogglesModel.INSTANCE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        for (int i = 1; i <= LINES; i++) {
            lines.add(TextFormatting.GRAY + I18n.format("item.cwflash.echo_lens.info" + i));
        }
    }
}
