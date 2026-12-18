package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.suit.SuitControls;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.WeakHashMap;

/** Tracks suits that are growing out of a ring or shrinking into one. */
public final class SuitAnimations {
    /** A stored suit stays hidden for this much longer, so it cannot flash back before the server removes it. */
    private static final int HIDDEN_TICKS = 10;

    private record Change(long startTime, boolean puttingOn) {}

    private static final Map<Entity, Change> CHANGES = new WeakHashMap<>();

    static void start(Entity wearer, boolean puttingOn) {
        CHANGES.put(wearer, new Change(wearer.level().getGameTime(), puttingOn));
    }

    /** The current size of someone's suit, from 0 when it is inside the ring to 1 when it is fully on. */
    public static float getSize(Entity wearer) {
        Change change = CHANGES.get(wearer);
        if (change == null) {
            return 1;
        }
        float age = wearer.level().getGameTime() - change.startTime + Minecraft.getInstance().getFrameTime();
        if (age < 0 || age > SuitControls.CHANGE_TICKS + (change.puttingOn ? 0 : HIDDEN_TICKS)) {
            CHANGES.remove(wearer);
            return 1;
        }
        float progress = Math.min(1, age / SuitControls.CHANGE_TICKS);
        float smooth = progress * progress * (3 - 2 * progress);
        return change.puttingOn ? smooth : 1 - smooth;
    }

    private SuitAnimations() {}
}
