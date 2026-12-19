package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModSounds;
import lucraft.mods.lucraftcore.superpowers.abilities.Ability;
import lucraft.mods.lucraftcore.superpowers.abilities.AbilityHeld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Held up in front like a shield made of sound. Arrows and fireballs bounce off it and attackers are pushed away.
 * It only covers the front, and it tires the user out: the time left is shown as the ability's cooldown.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public class AbilityBarrier extends AbilityHeld {
    private static final int ICON = 4;
    private static final double REACH = 3.5;
    private static final int HUM_TICKS = 18;
    private static final int XP = 3;

    public AbilityBarrier(EntityLivingBase entity) {
        super(entity);
    }

    public static boolean isUp(EntityLivingBase entity) {
        for (Ability ability : Ability.getAbilities(entity)) {
            if (ability instanceof AbilityBarrier && ability.isUnlocked() && ability.isEnabled()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void updateTick() {
        if (entity.world.isRemote) {
            return;
        }
        if (ticks % HUM_TICKS == 1) {
            ModSounds.play(entity, ModSounds.BARRIER_HUM, 0.5F, 1);
        }
        for (Entity incoming : entity.world.getEntitiesWithinAABBExcludingEntity(entity, entity.getEntityBoundingBox().grow(REACH))) {
            if ((incoming instanceof IProjectile || incoming instanceof EntityFireball) && bounce(incoming)) {
                ModSounds.play(entity, ModSounds.BARRIER_HIT, 0.8F, 0.9F + entity.getRNG().nextFloat() * 0.3F);
                Resonance.practise(entity, XP);
            }
        }
    }

    private boolean bounce(Entity projectile) {
        Vec3d motion = new Vec3d(projectile.motionX, projectile.motionY, projectile.motionZ);
        Vec3d toUser = entity.getPositionEyes(1).subtract(projectile.getPositionVector());
        if (motion.lengthSquared() < 0.01 || motion.dotProduct(toUser) <= 0 || !isInFront(entity, projectile.getPositionVector())
                || projectile instanceof EntityArrow && ((EntityArrow) projectile).shootingEntity == entity) {
            return false;
        }
        projectile.motionX *= -0.6;
        projectile.motionY = projectile.motionY * -0.6 + 0.1;
        projectile.motionZ *= -0.6;
        projectile.velocityChanged = true;
        if (projectile instanceof EntityFireball) {
            EntityFireball fireball = (EntityFireball) projectile;
            fireball.accelerationX *= -1;
            fireball.accelerationY *= -1;
            fireball.accelerationZ *= -1;
        }
        return true;
    }

    private static boolean isInFront(EntityLivingBase user, Vec3d point) {
        return point.subtract(user.getPositionEyes(1)).dotProduct(user.getLookVec()) > 0;
    }

    /** Anything that goes through armour goes through this too, such as a phasing speedster's strike. */
    @SubscribeEvent
    public static void block(LivingAttackEvent event) {
        EntityLivingBase user = event.getEntityLiving();
        Vec3d from = event.getSource().getDamageLocation();
        if (user.world.isRemote || from == null || event.getSource().isUnblockable() || !isInFront(user, from) || !isUp(user)) {
            return;
        }
        event.setCanceled(true);
        ModSounds.play(user, ModSounds.BARRIER_HIT, 1, 0.8F);
        Resonance.practise(user, XP);
        Entity attacker = event.getSource().getImmediateSource();
        if (attacker instanceof EntityLivingBase) {
            ((EntityLivingBase) attacker).knockBack(user, 0.9F, user.posX - attacker.posX, user.posZ - attacker.posZ);
            attacker.velocityChanged = true;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void drawIcon(Minecraft mc, Gui gui, int x, int y) {
        AbilityIcons.draw(mc, ICON, x, y);
    }
}
