package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import lucraft.mods.lucraftcore.superpowers.Superpower;
import lucraft.mods.lucraftcore.superpowers.SuperpowerHandler;
import lucraft.mods.lucraftcore.superpowers.abilities.Ability;
import lucraft.mods.lucraftcore.superpowers.abilities.AbilityEntry;
import lucraft.mods.lucraftcore.superpowers.abilities.predicates.AbilityConditionLevel;
import lucraft.mods.lucraftcore.superpowers.abilities.supplier.AbilityContainer;
import lucraft.mods.lucraftcore.superpowers.abilities.supplier.AbilityContainerSuperpower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A metahuman power about vibration: seeing the echoes things leave behind, shaking things apart, sensing living
 * things and opening breaches. It is an ordinary Lucraft: Core superpower, so it uses the same ability bar, keys and
 * levels as the speedsters, and a player can only have one power at a time.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class Resonance extends Superpower {
    public static final Resonance POWER = new Resonance();

    public static final int MAX_LEVEL = 10;
    public static final int PULSE_LEVEL = 3;
    public static final int BARRIER_LEVEL = 4;
    public static final int BREACH_LEVEL = 5;
    public static final int QUAKE_LEVEL = 6;
    public static final int DISCORD_LEVEL = 7;
    /** When breaches can be opened straight into a vision. */
    public static final int BREACH_TO_VISION_LEVEL = 8;

    private static final int XP_PER_LEVEL = 30;
    private static final int VIOLET = 0x9B4DFF;
    private static final ResourceLocation ICON = CWFlash.id("textures/gui/resonance.png");

    private Resonance() {
        super("cwflash.resonance");
        setRegistryName(CWFlash.id("resonance"));
    }

    @Override
    public Ability.AbilityMap addDefaultAbilities(EntityLivingBase entity, Ability.AbilityMap abilities, Ability.EnumAbilityContext context) {
        abilities.put("echo_sight", new AbilityEchoSight(entity).setMaxCooldown(6 * 20));
        abilities.put("shockwave", new AbilityShockwave(entity).setMaxCooldown(3 * 20));
        abilities.put("pulse", new AbilityPulse(entity).setMaxCooldown(15 * 20).addCondition(new AbilityConditionLevel(PULSE_LEVEL)));
        abilities.put("breach", new AbilityBreach(entity).setMaxCooldown(20).addCondition(new AbilityConditionLevel(BREACH_LEVEL)));
        abilities.put("barrier", new AbilityBarrier(entity).setMaxCooldown(8 * 20).addCondition(new AbilityConditionLevel(BARRIER_LEVEL)));
        abilities.put("quake", new AbilityQuake(entity).setMaxCooldown(10 * 20).addCondition(new AbilityConditionLevel(QUAKE_LEVEL)));
        abilities.put("discord", new AbilityDiscord(entity).setMaxCooldown(20 * 20).addCondition(new AbilityConditionLevel(DISCORD_LEVEL)));
        return abilities;
    }

    @Override
    public boolean canLevelUp() {
        return true;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public int getXPForLevel(int level) {
        return level * XP_PER_LEVEL;
    }

    @Override
    public int getCapsuleColor() {
        return VIOLET;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderIcon(Minecraft mc, Gui gui, int x, int y) {
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(ICON);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 32, 32, 32, 32);
    }

    public static boolean has(EntityLivingBase entity) {
        return SuperpowerHandler.hasSuperpower(entity, POWER);
    }

    public static int level(EntityLivingBase entity) {
        AbilityContainer abilities = Ability.getAbilityContainer(Ability.EnumAbilityContext.SUPERPOWER, entity);
        return abilities instanceof AbilityContainerSuperpower ? Math.max(1, ((AbilityContainerSuperpower) abilities).getLevel()) : 1;
    }

    /** Using the power is how it gets stronger. */
    static void practise(EntityLivingBase entity, int xp) {
        AbilityContainer abilities = Ability.getAbilityContainer(Ability.EnumAbilityContext.SUPERPOWER, entity);
        if (has(entity) && abilities instanceof AbilityContainerSuperpower) {
            ((AbilityContainerSuperpower) abilities).addXP(xp);
        }
    }

    /** Shows a short message above the player's hotbar. */
    public static void tell(EntityPlayer player, String message, Object... parts) {
        player.sendStatusMessage(new TextComponentTranslation("message.cwflash." + message, parts), true);
    }

    @SubscribeEvent
    public static void registerPower(RegistryEvent.Register<Superpower> event) {
        event.getRegistry().register(POWER);
    }

    @SubscribeEvent
    public static void registerAbilities(RegistryEvent.Register<AbilityEntry> event) {
        event.getRegistry().registerAll(
                new AbilityEntry(AbilityEchoSight.class, CWFlash.id("echo_sight")),
                new AbilityEntry(AbilityShockwave.class, CWFlash.id("shockwave")),
                new AbilityEntry(AbilityPulse.class, CWFlash.id("pulse")),
                new AbilityEntry(AbilityBreach.class, CWFlash.id("breach")),
                new AbilityEntry(AbilityBarrier.class, CWFlash.id("barrier")),
                new AbilityEntry(AbilityQuake.class, CWFlash.id("quake")),
                new AbilityEntry(AbilityDiscord.class, CWFlash.id("discord")));
    }
}
