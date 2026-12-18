package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.suit.SuitArmorItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The finishing touches that make suits fit players. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID, value = Dist.CLIENT)
public final class SuitRenderEvents {
    /**
     * Player skins have a loose second layer for hair and jackets that would poke out through a tight suit,
     * so it is hidden under each piece worn. Minecraft shows it again by itself for the next player.
     * Runs first so that the afterimages of a phasing speedster are tidied up too.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hideLooseSkin(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (SuitAnimations.getSize(player) < 1) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        ItemStack cowl = player.getItemBySlot(EquipmentSlot.HEAD);
        if (SuitArmorItem.isSuit(cowl) && !SuitArmorItem.isHoodDown(cowl)) {
            model.hat.visible = false;
        }
        if (wears(player, EquipmentSlot.CHEST)) {
            model.jacket.visible = false;
            model.leftSleeve.visible = false;
            model.rightSleeve.visible = false;
        }
        if (wears(player, EquipmentSlot.LEGS) || wears(player, EquipmentSlot.FEET)) {
            model.leftPants.visible = false;
            model.rightPants.visible = false;
        }
    }

    private static boolean wears(Player player, EquipmentSlot slot) {
        return SuitArmorItem.isSuit(player.getItemBySlot(slot));
    }

    /** Shows the suit's sleeve and glove in first person, which Minecraft does not do for armour. */
    @SubscribeEvent
    public static void drawSleeve(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        ItemStack top = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(top.getItem() instanceof SuitArmorItem armor) || SuitAnimations.getSize(player) < 1) {
            return;
        }
        boolean slim = SuitArmorExtensions.hasSlimArms(player);
        SuitModel model = SuitModel.Set.get(EquipmentSlot.CHEST, slim);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm;

        // The same pose Minecraft uses for a bare arm
        arm.setPos(right ? -5 : 5, slim ? 2.5F : 2, 0);
        arm.setRotation(0, 0, right ? 0.1F : -0.1F);
        arm.visible = true;
        ResourceLocation texture = new ResourceLocation(SuitArmorItem.texture(armor.getSuit(), EquipmentSlot.CHEST));
        arm.render(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.armorCutoutNoCull(texture)),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        event.setCanceled(true);
    }

    private SuitRenderEvents() {}
}
