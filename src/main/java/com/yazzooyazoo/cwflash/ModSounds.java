package com.yazzooyazoo.cwflash;

import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The addon's own sounds. */
@Mod.EventBusSubscriber(modid = CWFlash.MOD_ID)
public final class ModSounds {
    public static final SoundEvent VISION = sound("vision");
    public static final SoundEvent DANGER = sound("danger");
    public static final SoundEvent SHOCKWAVE = sound("shockwave");
    public static final SoundEvent PULSE = sound("pulse");
    public static final SoundEvent BARRIER_HUM = sound("barrier_hum");
    public static final SoundEvent BARRIER_HIT = sound("barrier_hit");
    public static final SoundEvent QUAKE = sound("quake");
    public static final SoundEvent DISCORD = sound("discord");
    public static final SoundEvent BREACH_OPEN = sound("breach_open");
    public static final SoundEvent BREACH_CLOSE = sound("breach_close");
    public static final SoundEvent BREACH_HUM = sound("breach_hum");
    public static final SoundEvent BREACH_TRAVEL = sound("breach_travel");

    private static SoundEvent sound(String name) {
        return new SoundEvent(CWFlash.id(name)).setRegistryName(CWFlash.id(name));
    }

    /** Plays a sound for everyone near an entity. Server only. */
    public static void play(Entity at, SoundEvent sound, float volume, float pitch) {
        at.world.playSound(null, at.posX, at.posY, at.posZ, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().registerAll(VISION, DANGER, SHOCKWAVE, PULSE, BARRIER_HUM, BARRIER_HIT, QUAKE, DISCORD,
                BREACH_OPEN, BREACH_CLOSE, BREACH_HUM, BREACH_TRAVEL);
    }

    private ModSounds() {}
}
