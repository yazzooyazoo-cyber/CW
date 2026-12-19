package com.yazzooyazoo.cwflash.resonance;

import com.yazzooyazoo.cwflash.Speedsters;
import com.yazzooyazoo.cwflash.blur.BlurControl;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import java.util.List;

/**
 * Seeing through touch. Holding something that used to belong to someone shows a small model of where they are now.
 * Touching a block with an empty hand shows what happened there before.
 */
public class AbilityEchoSight extends ResonanceAbility {
    private static final double TOUCH_REACH = 5;
    private static final int PAST_RADIUS = 6;
    private static final int LINES_IN_CHAT = 5;
    private static final int XP = 10;
    private static final String[] DIRECTIONS = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};

    public AbilityEchoSight(EntityLivingBase entity) {
        super(entity, 0);
    }

    @Override
    boolean use(EntityPlayerMP player) {
        ItemStack held = player.getHeldItemMainhand();
        boolean saw = held.isEmpty() ? seePast(player) : held.getItem() instanceof ItemBed ? seeHome(player) : seeOwner(player, held);
        if (saw) {
            player.world.playSound(null, player.getPosition(), SoundEvents.BLOCK_NOTE_CHIME, SoundCategory.PLAYERS, 0.8F, 0.5F);
            Resonance.practise(player, XP);
        }
        return saw;
    }

    private static boolean seePast(EntityPlayerMP player) {
        Vec3d eyes = player.getPositionEyes(1);
        RayTraceResult touched = player.world.rayTraceBlocks(eyes, eyes.add(player.getLookVec().scale(TOUCH_REACH)), false, false, false);
        if (touched == null || touched.typeOfHit != RayTraceResult.Type.BLOCK) {
            Resonance.tell(player, "echo.touch_something");
            return false;
        }
        List<Moment> moments = PastRecorder.near(player.world, touched.getBlockPos(), PAST_RADIUS);
        if (moments.isEmpty()) {
            Resonance.tell(player, "echo.no_past");
            return false;
        }
        ModNetwork.showPast(player, moments);
        Resonance.tell(player, "echo.past");
        for (Moment moment : moments.subList(0, Math.min(LINES_IN_CHAT, moments.size()))) {
            player.sendMessage(moment.describe(player.world.getTotalWorldTime()));
        }
        return true;
    }

    private static boolean seeHome(EntityPlayerMP player) {
        World overworld = player.mcServer.getWorld(0);
        BlockPos bed = player.getBedLocation(0);
        if (bed == null) {
            Resonance.tell(player, "echo.no_home");
            return false;
        }
        show(player, new TextComponentTranslation("message.cwflash.echo.home"), overworld, new Vec3d(bed).addVector(0.5, 0, 0.5), null);
        return true;
    }

    private static boolean seeOwner(EntityPlayerMP player, ItemStack held) {
        Imprints.Owner owner = Imprints.of(player, held);
        if (owner == null) {
            Resonance.tell(player, "echo.no_imprint");
            return false;
        }
        return owner.player != null ? seePlayer(player, owner) : seeNearestMob(player, owner.mob);
    }

    private static boolean seePlayer(EntityPlayerMP player, Imprints.Owner owner) {
        EntityPlayerMP target = player.mcServer.getPlayerList().getPlayerByUUID(owner.player);
        if (target == null) {
            Resonance.tell(player, "echo.faint", owner.name);
            return false;
        }
        if (BlurControl.isBlurring(target) || Speedsters.isPhasing(target)) {
            Resonance.tell(player, "echo.blurred", owner.name);
            return false;
        }
        show(player, target.getDisplayName(), target.world, target.getPositionVector(), target);
        Resonance.tell(target, "echo.watched");
        return true;
    }

    private static boolean seeNearestMob(EntityPlayerMP player, ResourceLocation type) {
        Entity nearest = null;
        for (Entity entity : player.world.loadedEntityList) {
            if (entity.isEntityAlive() && type.equals(EntityList.getKey(entity))
                    && (nearest == null || entity.getDistanceSq(player) < nearest.getDistanceSq(player))) {
                nearest = entity;
            }
        }
        if (nearest == null) {
            Resonance.tell(player, "echo.faint", new TextComponentTranslation("entity." + EntityList.getTranslationName(type) + ".name"));
            return false;
        }
        show(player, nearest.getDisplayName(), nearest.world, nearest.getPositionVector(), nearest);
        return true;
    }

    private static void show(EntityPlayerMP player, ITextComponent name, World world, Vec3d place, Entity target) {
        ModNetwork.showScene(player, Scene.capture(world, place, name, target, player));
        if (world != player.world) {
            Resonance.tell(player, "echo.elsewhere", name, world.provider.getDimensionType().getName());
            return;
        }
        Vec3d way = place.subtract(player.getPositionVector());
        int direction = MathHelper.floor(Math.toDegrees(Math.atan2(-way.x, way.z)) / 45 + 0.5) & 7;
        Resonance.tell(player, "echo.where", name, Math.round(way.lengthVector()),
                new TextComponentTranslation("message.cwflash.direction." + DIRECTIONS[direction]));
    }
}
