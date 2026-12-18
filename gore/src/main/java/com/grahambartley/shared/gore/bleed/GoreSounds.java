package com.grahambartley.shared.gore.bleed;

import com.grahambartley.shared.gore.Gore;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class GoreSounds {

  public static final SoundEvent BLEEDING_DRIP = register("entity.bleeding.drip");

  private GoreSounds() {}

  public static void register() {}

  private static SoundEvent register(final String path) {
    final Identifier id = Gore.id(path);
    return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
  }
}
