package com.grahambartley.shared.guns.fire;

import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class GunNoise {

  static final float LOWEST_PITCH = 0.9F;
  static final float PITCH_SPREAD = 0.2F;

  private GunNoise() {}

  public static float variedPitch(final Random random) {
    return LOWEST_PITCH + random.nextFloat() * PITCH_SPREAD;
  }

  public static void play(final Entity source, final Optional<Identifier> sound) {
    play(source, source.getPos(), sound, 0.0);
  }

  public static void play(
      final Entity source, final Vec3d at, final Optional<Identifier> sound, final double heardAt) {
    sound.ifPresent(
        id ->
            source
                .getWorld()
                .playSound(
                    null,
                    at.x,
                    at.y,
                    at.z,
                    event(id, heardAt),
                    SoundCategory.PLAYERS,
                    1.0F,
                    variedPitch(source.getWorld().getRandom())));
  }

  static SoundEvent event(final Identifier id, final double heardAt) {
    return heardAt > 0.0 ? SoundEvent.of(id, (float) heardAt) : SoundEvent.of(id);
  }
}
