package com.yazzooyazoo.cwflash.power.speedster;

import com.yazzooyazoo.cwflash.CWConfig;
import com.yazzooyazoo.cwflash.power.Power;
import com.yazzooyazoo.cwflash.power.PowerInput;
import com.yazzooyazoo.cwflash.power.PowerType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Super speed. TOGGLE turns it on and off, UP and DOWN shift gear, and abilities 1 to 3 are
 * {@link Phasing phasing}, blurring and {@link LightningThrow throwing lightning}.
 * Running uses Speed Force energy and earns XP, and levels unlock more energy and gears.
 */
public class SpeedsterPower extends Power {
    private static final UUID SPEED_MODIFIER = UUID.fromString("5b0c7a0e-6c1d-4d0a-9d0c-2f5f6a1f7c01");
    private static final UUID STEP_MODIFIER = UUID.fromString("5b0c7a0e-6c1d-4d0a-9d0c-2f5f6a1f7c02");

    /** Added to the normal step height of 0.6, so speedsters run up full blocks without jumping. */
    private static final double STEP_HEIGHT_BONUS = 0.65;
    static final double TICKS_PER_SECOND = 20;
    /** Less movement than this in a tick counts as standing still. */
    private static final double MIN_MOVE = 0.05;
    /** More movement than this in a tick is a teleport, not running. */
    static final double MAX_MOVE = 10;

    private final SpeedsterStats stats = new SpeedsterStats();
    private final SpeedsterStyle style = new SpeedsterStyle();
    private final Phasing phasing = new Phasing(this);

    // Only used while the game is running, so not saved.
    @Nullable
    private Vec3 lastPosition;
    @Nullable
    private ResourceKey<Level> lastDimension;
    private float lastExhaustion;

    public SpeedsterPower(PowerType type) {
        super(type);
    }

    /** Read this freely. If you change it on the server, call {@link #markDirty()} afterwards. */
    public SpeedsterStats getStats() {
        return stats;
    }

    /** How this player's lightning and phasing look. */
    public SpeedsterStyle getStyle() {
        return style;
    }

    public Phasing getPhasing() {
        return phasing;
    }

    @Override
    public void serverTick(ServerPlayer player) {
        double distance = distanceRun(player);

        if (stats.isActive() && distance > MIN_MOVE) {
            run(player, distance);
        } else if (!stats.isPhasing() && !stats.isBlurring() && stats.regenEnergy(CWConfig.ENERGY_REGEN.get() / TICKS_PER_SECOND)) {
            markDirty();
        }

        if (stats.isBlurring()) {
            markDirty();
            if (stats.drainEnergy(CWConfig.BLUR_DRAIN.get() / TICKS_PER_SECOND)) {
                showStatus(player, Component.translatable("message.cwflash.exhausted"));
            }
        }
        phasing.tick(player);
        easeHunger(player);
        updateMovement(player);
    }

    private void run(ServerPlayer player, double distance) {
        markDirty();
        stats.addCharge(distance);

        int oldLevel = stats.getLevel();
        if (stats.addXp(distance * CWConfig.XP_PER_BLOCK.get()) > 0) {
            player.displayClientMessage(Component.translatable("message.cwflash.level_up", stats.getLevel()), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
            announceUnlock(player, oldLevel, "blur", SpeedsterStats.BLUR_LEVEL);
            announceUnlock(player, oldLevel, "phase", SpeedsterStats.PHASE_LEVEL);
            announceUnlock(player, oldLevel, "lightning", SpeedsterStats.LIGHTNING_LEVEL);
            announceUnlock(player, oldLevel, "train", SpeedsterStats.PHASE_CARTS_LEVEL);
            announceUnlock(player, oldLevel, "strike", SpeedsterStats.PHASE_STRIKE_LEVEL);
        }

        double drain = CWConfig.ENERGY_DRAIN_PER_GEAR.get() * stats.getGear() / TICKS_PER_SECOND;
        if (stats.drainEnergy(drain)) {
            showStatus(player, Component.translatable("message.cwflash.exhausted"));
        }
    }

    private void announceUnlock(ServerPlayer player, int oldLevel, String ability, int neededLevel) {
        if (oldLevel < neededLevel && stats.getLevel() >= neededLevel) {
            player.displayClientMessage(Component.translatable("message.cwflash.unlocked", abilityName(ability)), false);
        }
    }

    /** Returns whether the player's level is high enough, telling them the level they need if not. */
    boolean checkUnlocked(ServerPlayer player, String ability, int neededLevel) {
        if (stats.getLevel() >= neededLevel) {
            return true;
        }
        showStatus(player, Component.translatable("message.cwflash.locked", abilityName(ability), neededLevel));
        return false;
    }

    private static Component abilityName(String ability) {
        return Component.translatable("ability.cwflash." + ability);
    }

    /** How far the player moved on foot since the last tick, ignoring teleports, flying and riding. */
    private double distanceRun(ServerPlayer player) {
        Vec3 position = player.position();
        ResourceKey<Level> dimension = player.level().dimension();

        double distance = 0;
        if (lastPosition != null && dimension.equals(lastDimension)) {
            distance = position.subtract(lastPosition).horizontalDistance();
        }
        lastPosition = position;
        lastDimension = dimension;

        boolean onFoot = !player.isPassenger() && !player.isFallFlying() && !player.getAbilities().flying;
        return onFoot && distance <= MAX_MOVE ? distance : 0;
    }

    /**
     * Minecraft charges hunger per block, which would starve a speedster in seconds.
     * This scales it so running costs about the same per second as normal sprinting.
     */
    private void easeHunger(ServerPlayer player) {
        FoodData food = player.getFoodData();
        float gained = food.getExhaustionLevel() - lastExhaustion;
        if (stats.isActive() && gained > 0) {
            food.setExhaustion(lastExhaustion + (float) (gained / (1 + speedBonus())));
        }
        lastExhaustion = food.getExhaustionLevel();
    }

    private double speedBonus() {
        return stats.getGear() * CWConfig.SPEED_PER_GEAR.get();
    }

    private void updateMovement(ServerPlayer player) {
        boolean active = stats.isActive();
        setModifier(player, Attributes.MOVEMENT_SPEED, SPEED_MODIFIER, "CWFlash speed",
                active ? speedBonus() : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        setModifier(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_MODIFIER, "CWFlash step height",
                active ? STEP_HEIGHT_BONUS : 0, AttributeModifier.Operation.ADDITION);
    }

    /** Makes sure the modifier has exactly this amount. An amount of 0 removes it. */
    private static void setModifier(ServerPlayer player, Attribute attribute, UUID id, String name,
                                    double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        double currentAmount = current == null ? 0 : current.getAmount();
        if (currentAmount == amount) {
            return;
        }
        instance.removeModifier(id);
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(id, name, amount, operation));
        }
    }

    @Override
    public void onInput(ServerPlayer player, PowerInput input) {
        switch (input) {
            case TOGGLE -> toggle(player);
            case UP -> shiftGear(player, 1);
            case DOWN -> shiftGear(player, -1);
            case ABILITY_1 -> phasing.toggle(player);
            case ABILITY_2 -> toggleBlur(player);
            case ABILITY_3 -> throwLightning(player);
        }
    }

    private void toggle(ServerPlayer player) {
        if (!stats.isActive() && stats.getEnergy() <= 0) {
            showStatus(player, Component.translatable("message.cwflash.exhausted"));
            return;
        }
        stats.setActive(!stats.isActive());
        markDirty();
        showStatus(player, stats.isActive()
                ? Component.translatable("message.cwflash.speed_on", stats.getGear())
                : Component.translatable("message.cwflash.speed_off"));
    }

    private void shiftGear(ServerPlayer player, int change) {
        if (stats.shiftGear(change)) {
            markDirty();
        }
        showStatus(player, Component.translatable("message.cwflash.gear", stats.getGear(), stats.getMaxGear()));
    }

    /** Vibrating to hide who you are, as Barry does in front of his father. */
    private void toggleBlur(ServerPlayer player) {
        if (!stats.isBlurring()) {
            if (!checkUnlocked(player, "blur", SpeedsterStats.BLUR_LEVEL)) {
                return;
            }
            if (stats.getEnergy() <= 0) {
                showStatus(player, Component.translatable("message.cwflash.exhausted"));
                return;
            }
        }
        stats.setBlurring(!stats.isBlurring());
        markDirty();
        showStatus(player, Component.translatable(stats.isBlurring() ? "message.cwflash.blur_on" : "message.cwflash.blur_off"));
    }

    private void throwLightning(ServerPlayer player) {
        if (!checkUnlocked(player, "lightning", SpeedsterStats.LIGHTNING_LEVEL)) {
            return;
        }
        if (!stats.spendCharge()) {
            showStatus(player, Component.translatable("message.cwflash.no_charge", (int) (stats.getCharge() * 100)));
            return;
        }
        markDirty();
        LightningThrow.fire(player, stats.getGear());
    }

    static void showStatus(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    @Override
    public void onInterrupted(ServerPlayer player) {
        phasing.interrupt(player);
    }

    @Override
    public void onRemoved(ServerPlayer player) {
        phasing.interrupt(player);
        stats.stopAll();
        updateMovement(player);
    }

    @Override
    public void onRespawn(ServerPlayer player) {
        stats.stopAll();
        stats.refillEnergy();
        markDirty();
    }

    @Override
    public void save(CompoundTag tag) {
        tag.putInt("Level", stats.getLevel());
        tag.putDouble("Xp", stats.getXp());
        tag.putDouble("Energy", stats.getEnergy());
        tag.putInt("Gear", stats.getGear());
        tag.putDouble("Charge", stats.getCharge());
        tag.putBoolean("Active", stats.isActive());
        tag.putBoolean("Phasing", stats.isPhasing());
        tag.putBoolean("Blurring", stats.isBlurring());

        CompoundTag styleTag = new CompoundTag();
        style.save(styleTag);
        tag.put("Style", styleTag);
    }

    @Override
    public void load(CompoundTag tag) {
        stats.restore(tag.getInt("Level"), tag.getDouble("Xp"), tag.getDouble("Energy"),
                tag.getInt("Gear"), tag.getDouble("Charge"));
        stats.setActive(tag.getBoolean("Active"));
        stats.setPhasing(tag.getBoolean("Phasing"));
        stats.setBlurring(tag.getBoolean("Blurring"));
        style.load(tag.getCompound("Style"));
    }
}
