package com.yazzooyazoo.cwflash.resonance;

import lucraft.mods.lucraftcore.superpowers.abilities.AbilityAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** An ability of the Resonance power that does one thing when its key is pressed. It only runs on the server. */
abstract class ResonanceAbility extends AbilityAction {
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
        AbilityIcons.draw(mc, icon, x, y);
    }
}
