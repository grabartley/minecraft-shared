package com.grahambartley.shared.awareness.sound;

import com.grahambartley.shared.awareness.Awareness;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

public final class AwarenessSounds {

  public static final SoundEvent NOTICE_TICK = register("notice_tick");
  public static final SoundEvent NOTICE_TONE = register("notice_tone");
  public static final SoundEvent NOTICE_STING = register("notice_sting");

  private AwarenessSounds() {}

  public static void register() {}

  private static SoundEvent register(final String name) {
    return Registry.register(
        Registries.SOUND_EVENT, Awareness.id(name), SoundEvent.of(Awareness.id(name)));
  }
}
