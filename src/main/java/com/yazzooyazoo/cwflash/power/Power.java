package com.yazzooyazoo.cwflash.power;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * A power that one particular player has, including its saved data and what it does.
 * Make a subclass for each metahuman ability.
 *
 * <p>Call {@link #markDirty()} whenever saved data changes so that players' games get the update.
 * The server is always in charge; the client only receives a copy to display.
 */
public abstract class Power {
    private final PowerType type;
    private boolean dirty;
    private boolean urgent;

    protected Power(PowerType type) {
        this.type = type;
    }

    public final PowerType getType() {
        return type;
    }

    /** Writes everything that should survive leaving the game. */
    public abstract void save(CompoundTag tag);

    /** Reads what {@link #save} wrote. Also used on the client when the server sends an update. */
    public abstract void load(CompoundTag tag);

    /** Runs 20 times a second on the server. */
    public void serverTick(ServerPlayer player) {}

    /** Runs on the server when the player presses a power key. */
    public void onInput(ServerPlayer player, PowerInput input) {}

    /** Runs on the server when the player loses this power. Undo any effects here. */
    public void onRemoved(ServerPlayer player) {}

    /** Runs on the server when the player dies or leaves the game. Stop anything still in progress. */
    public void onInterrupted(ServerPlayer player) {}

    /** Runs on the server when the player comes back after dying. */
    public void onRespawn(ServerPlayer player) {}

    public final void markDirty() {
        dirty = true;
    }

    /** Like {@link #markDirty()}, but for changes that players need to see straight away. */
    public final void markUrgent() {
        dirty = true;
        urgent = true;
    }

    public final boolean isUrgent() {
        return urgent;
    }

    /** Returns whether data changed since the last call. */
    final boolean consumeDirty() {
        boolean wasDirty = dirty;
        dirty = false;
        urgent = false;
        return wasDirty;
    }
}
