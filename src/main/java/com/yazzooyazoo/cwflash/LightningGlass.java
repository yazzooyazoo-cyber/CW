package com.yazzooyazoo.cwflash;

import lucraft.mods.speedsterheroes.entities.EntityLightning;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** SpeedsterHeroes' thrown lightning melts sand into glass where it lands. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class LightningGlass {
    @SubscribeEvent
    public static void meltSand(ProjectileImpactEvent.Throwable event) {
        RayTraceResult hit = event.getRayTraceResult();
        World world = event.getEntity().world;
        if (!CWConfig.lightningMakesGlass || world.isRemote || !(event.getThrowable() instanceof EntityLightning)
                || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        EntityLivingBase thrower = event.getThrowable().getThrower();
        if (!(thrower instanceof EntityPlayer)) {
            return;
        }
        BlockPos center = hit.getBlockPos();
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-1, -1, -1), center.add(1, 1, 1))) {
            EntityPlayer player = (EntityPlayer) thrower;
            if (world.getBlockState(pos).getBlock() == Blocks.SAND && world.isBlockModifiable(player, pos)
                    && player.canPlayerEdit(pos, EnumFacing.UP, player.getHeldItemMainhand())) {
                world.setBlockState(pos, Blocks.GLASS.getDefaultState());
            }
        }
    }

    private LightningGlass() {}
}
