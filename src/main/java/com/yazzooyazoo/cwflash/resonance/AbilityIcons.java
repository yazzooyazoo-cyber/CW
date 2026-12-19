package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The icons of every Resonance ability, side by side in one picture. */
@SideOnly(Side.CLIENT)
final class AbilityIcons {
    private static final ResourceLocation TEXTURE = CWFlash.id("textures/gui/resonance_abilities.png");
    private static final int COUNT = 7;

    static void draw(Minecraft mc, int icon, int x, int y) {
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(TEXTURE);
        Gui.drawModalRectWithCustomSizedTexture(x, y, icon * 16, 0, 16, 16, COUNT * 16, 16);
    }

    private AbilityIcons() {}
}
