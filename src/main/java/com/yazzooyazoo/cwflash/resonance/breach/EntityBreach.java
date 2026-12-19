package com.yazzooyazoo.cwflash.resonance.breach;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModSounds;
import com.yazzooyazoo.cwflash.network.ModNetwork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

/** The part of a breach that can be seen and gone through. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public class EntityBreach extends Entity {
    private static final DataParameter<EnumFacing> FACING = EntityDataManager.createKey(EntityBreach.class, DataSerializers.FACING);
    private static final DataParameter<Boolean> FIRST = EntityDataManager.createKey(EntityBreach.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> LINKED = EntityDataManager.createKey(EntityBreach.class, DataSerializers.BOOLEAN);
    private static final int TRACKING_RANGE = 96;

    private static final int VIEW_TICKS = 10;
    private static final double VIEW_DISTANCE = 32;
    private static final int HUM_TICKS = 34;

    private Breach breach;
    private int linkedTicks;

    /** Needed by Minecraft, to make the player's copy. */
    public EntityBreach(World world) {
        super(world);
        noClip = true;
        isImmuneToFire = true;
        setSize((float) Breach.HALF_WIDTH * 2, 0.1F);
    }

    EntityBreach(World world, Breach breach) {
        this(world);
        this.breach = breach;
        setPosition(breach.pos.x, breach.pos.y, breach.pos.z);
        dataManager.set(FACING, breach.facing);
        dataManager.set(FIRST, breach.first);
        dataManager.set(LINKED, breach.other != null);
    }

    @Override
    protected void entityInit() {
        dataManager.register(FACING, EnumFacing.NORTH);
        dataManager.register(FIRST, true);
        dataManager.register(LINKED, false);
    }

    public EnumFacing getFacing() {
        return dataManager.get(FACING);
    }

    public boolean isFirst() {
        return dataManager.get(FIRST);
    }

    public boolean isLinked() {
        return dataManager.get(LINKED);
    }

    @Override
    public void onUpdate() {
        ticksExisted++;
        if (world.isRemote) {
            if (ticksExisted % HUM_TICKS == 1) {
                world.playSound(posX, posY, posZ, ModSounds.BREACH_HUM, SoundCategory.PLAYERS, 0.35F, isFirst() ? 1 : 1.12F, false);
            }
            return;
        }
        if (breach == null || breach.entity != this) {
            setDead();
            return;
        }
        dataManager.set(LINKED, breach.other != null);
        linkedTicks = breach.other == null ? 0 : linkedTicks + 1;
        if (linkedTicks % VIEW_TICKS == 2) {
            showOtherSide();
        }
        if (breach.other != null) {
            AxisAlignedBB opening = breach.opening();
            for (Entity entity : world.getEntitiesWithinAABBExcludingEntity(this, opening.grow(4))) {
                if (breach.other != null && BreachTravel.canTravel(entity) && isEntering(entity, opening)) {
                    BreachTravel.send(entity, breach, breach.other);
                }
            }
        }
    }

    /** Sends players nearby what is on the other side, so that they can see through. */
    private void showOtherSide() {
        Breach other = breach.other;
        if (!CWConfig.seeThroughBreaches || !world.isAnyPlayerWithinRangeAt(posX, posY, posZ, VIEW_DISTANCE)) {
            return;
        }
        // The first time, the place is loaded if it has to be. After that it only changes while it is loaded
        World otherWorld = linkedTicks < VIEW_TICKS ? world.getMinecraftServer().getWorld(other.dimension) : DimensionManager.getWorld(other.dimension);
        if (otherWorld != null && (linkedTicks < VIEW_TICKS || otherWorld.isBlockLoaded(new BlockPos(other.pos)))) {
            ModNetwork.showBreachView(this, otherWorld, other.pos, other.facing);
        }
    }

    /** Arrows can be too fast to ever be inside the opening, so their next step is checked too. */
    private static boolean isEntering(Entity entity, AxisAlignedBB opening) {
        if (entity.getEntityBoundingBox().intersects(opening)) {
            return true;
        }
        Vec3d pos = entity.getPositionVector();
        return entity instanceof IProjectile
                && opening.calculateIntercept(pos, pos.addVector(entity.motionX, entity.motionY, entity.motionZ)) != null;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return getEntityBoundingBox().grow(Breach.HALF_HEIGHT);
    }

    /** Breaches are never saved with the world. */
    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}

    @SubscribeEvent
    public static void register(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityBreach.class)
                .id(CWFlash.id("breach"), 0).name(CWFlash.MOD_ID + ".breach").tracker(TRACKING_RANGE, 20, false).build());
    }
}
