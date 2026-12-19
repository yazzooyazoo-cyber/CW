package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModSounds;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shakes the ground. A ring spreads out from the user and throws everyone standing on the ground into the air as it
 * reaches them, so jumping over it is the way to dodge. It doesn't break any blocks.
 */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public class AbilityQuake extends ResonanceAbility {
    public static final float BLOCKS_PER_TICK = 0.8F;
    private static final double HEIGHT = 2.5;
    private static final int SLOW_TICKS = 60;
    private static final int XP = 5;

    private static final List<Ring> SPREADING = new ArrayList<>();

    private static final class Ring {
        final EntityPlayerMP user;
        final Vec3d center;
        final float range;
        final Set<EntityLivingBase> hit = new HashSet<>();
        float radius = 1;

        Ring(EntityPlayerMP user, float range) {
            this.user = user;
            this.center = user.getPositionVector();
            this.range = range;
        }
    }

    public AbilityQuake(EntityLivingBase entity) {
        super(entity, 5);
    }

    @Override
    boolean use(EntityPlayerMP player) {
        if (!player.onGround) {
            Resonance.tell(player, "quake.not_on_ground");
            return false;
        }
        float range = 6 + Resonance.level(player) * 0.6F;
        SPREADING.add(new Ring(player, range));
        ModNetwork.showQuake(player, range);
        ModSounds.play(player, ModSounds.QUAKE, 2, 1);
        return true;
    }

    @SubscribeEvent
    public static void spread(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SPREADING.removeIf(ring -> {
                ring.radius += BLOCKS_PER_TICK;
                shake(ring);
                return ring.radius >= ring.range || ring.user.hasDisconnected();
            });
        }
    }

    private static void shake(Ring ring) {
        AxisAlignedBB area = new AxisAlignedBB(ring.center.x, ring.center.y, ring.center.z, ring.center.x, ring.center.y, ring.center.z)
                .grow(ring.radius, HEIGHT, ring.radius);
        for (EntityLivingBase living : ring.user.getServerWorld().getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            Vec3d away = living.getPositionVector().subtract(ring.center);
            away = new Vec3d(away.x, 0, away.z);
            if (living == ring.user || living instanceof EntityArmorStand || !living.onGround || ring.hit.contains(living)
                    || Math.abs(away.lengthVector() - ring.radius) > 1.5 || !Targeting.mayHurt(ring.user, living)) {
                continue;
            }
            ring.hit.add(living);
            if (living.attackEntityFrom(new EntityDamageSource("cwflash.quake", ring.user), (float) CWConfig.quakeDamage)) {
                away = away.normalize().scale(0.25);
                living.addVelocity(away.x, 0.65, away.z);
                living.velocityChanged = true;
                living.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, SLOW_TICKS, 2));
                Resonance.practise(ring.user, XP);
            }
        }
    }

    public static void forgetEverything() {
        SPREADING.clear();
    }
}
