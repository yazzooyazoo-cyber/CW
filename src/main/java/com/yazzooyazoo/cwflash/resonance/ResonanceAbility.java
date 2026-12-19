package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import lucraft.mods.lucraftcore.superpowers.abilities.AbilityAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** An ability of the Resonance power: it only runs on the server, and draws its icon from one shared picture. */
abstract class ResonanceAbility extends AbilityAction {
    private static final ResourceLocation ICONS = CWFlash.id("textures/gui/resonance_abilities.png");
    private static final int ICON_COUNT = 4;

    private final int icon;

    ResonanceAbility(EntityLivingBase entity, int icon) {
        super(entity);
        this.icon = icon;
    }

    @Override
    public final boolean action() {
        return entity instanceof EntityPlayerMP && !((EntityPlayerMP) entity).isSpectator() && use((EntityPlayerMP) entity);
    }

    /** Returns whether it did anything. If not, it can be used again straight away. */
    abstract boolean use(EntityPlayerMP player);

    @Override
    @SideOnly(Side.CLIENT)
    public void drawIcon(Minecraft mc, Gui gui, int x, int y) {
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(ICONS);
        Gui.drawModalRectWithCustomSizedTexture(x, y, icon * 16, 0, 16, 16, ICON_COUNT * 16, 16);
    }
}
