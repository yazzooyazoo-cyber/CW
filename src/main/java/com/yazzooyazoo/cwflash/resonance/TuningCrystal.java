package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModBlocks;
import lucraft.mods.lucraftcore.superpowers.SuperpowerHandler;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Gives the Resonance power to someone who has no power yet. */
public class TuningCrystal extends Item {
    public TuningCrystal() {
        setRegistryName(CWFlash.id("tuning_crystal"));
        setUnlocalizedName(CWFlash.MOD_ID + ".tuning_crystal");
        setCreativeTab(ModBlocks.TAB);
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        if (!SuperpowerHandler.hasSuperpower(player)) {
            SuperpowerHandler.giveSuperpower(player, Resonance.POWER);
        } else {
            Resonance.tell(player, "crystal.already_powered");
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        if (!Resonance.has(player)) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        stack.shrink(1);
        world.playSound(null, player.getPosition(), SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.PLAYERS, 0.4F, 1.6F);
        player.sendMessage(new TextComponentTranslation("message.cwflash.crystal.awakened"));
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        lines.add(TextFormatting.GRAY + I18n.format("item.cwflash.tuning_crystal.info"));
    }
}
