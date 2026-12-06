package com.grinandrij80blip.manik;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** All MANIK sound events. Files live in assets/manik/sounds (see CREDITS-sounds.md). */
public final class ManikSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ManikMod.MOD_ID);

    /** name -> length in ticks (the /sounds command repeats a clip this often). */
    public static final Map<String, Integer> LENGTHS = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<SoundEvent>> BY_NAME = new LinkedHashMap<>();

    private static RegistryObject<SoundEvent> reg(String name, int ticks) {
        LENGTHS.put(name, ticks);
        RegistryObject<SoundEvent> object = SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(Identifier.parse(ManikMod.MOD_ID + ":" + name)));
        BY_NAME.put(name, object);
        return object;
    }

    public static final RegistryObject<SoundEvent> GENERATOR_WORK = reg("generator_work", 24);
    public static final RegistryObject<SoundEvent> GENERATOR_DONE = reg("generator_done", 9);
    public static final RegistryObject<SoundEvent> HEARTBEAT = reg("heartbeat", 9);
    public static final RegistryObject<SoundEvent> MEDKIT_USE = reg("medkit_use", 16);
    public static final RegistryObject<SoundEvent> MEDKIT_DONE = reg("medkit_done", 11);
    public static final RegistryObject<SoundEvent> KNIFE_HIT = reg("knife_hit", 12);
    public static final RegistryObject<SoundEvent> DAGGER_HIT = reg("dagger_hit", 12);
    public static final RegistryObject<SoundEvent> CROWBAR_HIT = reg("crowbar_hit", 19);
    public static final RegistryObject<SoundEvent> STUN_ZAP = reg("stun_zap", 26);
    public static final RegistryObject<SoundEvent> WRENCH_USE = reg("wrench_use", 9);
    public static final RegistryObject<SoundEvent> HAY_HIT = reg("hay_hit", 8);

    public static SoundEvent get(String name) {
        RegistryObject<SoundEvent> object = BY_NAME.get(name);
        return object == null ? null : object.get();
    }

    public static Identifier id(String name) {
        return Identifier.parse(ManikMod.MOD_ID + ":" + name);
    }

    private ManikSounds() {}
}
