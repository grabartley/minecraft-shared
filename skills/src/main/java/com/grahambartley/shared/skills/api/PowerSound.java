package com.grahambartley.shared.skills.api;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public record PowerSound(Identifier id, float volume, float pitch, float pitchSpread) {

  public static final float MAX_VOLUME = 4.0F;
  public static final float MIN_PITCH = 0.5F;
  public static final float MAX_PITCH = 2.0F;
  public static final float MAX_PITCH_SPREAD = 0.5F;
  public static final float DEFAULT_PITCH_SPREAD = 0.1F;

  private static final Codec<PowerSound> FULL_CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.fieldOf("id").forGetter(PowerSound::id),
                      Codec.floatRange(0.0F, MAX_VOLUME)
                          .optionalFieldOf("volume", 1.0F)
                          .forGetter(PowerSound::volume),
                      Codec.floatRange(MIN_PITCH, MAX_PITCH)
                          .optionalFieldOf("pitch", 1.0F)
                          .forGetter(PowerSound::pitch),
                      Codec.floatRange(0.0F, MAX_PITCH_SPREAD)
                          .optionalFieldOf("pitch_spread", DEFAULT_PITCH_SPREAD)
                          .forGetter(PowerSound::pitchSpread))
                  .apply(instance, PowerSound::new));

  public static final Codec<PowerSound> CODEC =
      Codec.either(Identifier.CODEC, FULL_CODEC)
          .xmap(either -> either.map(PowerSound::of, sound -> sound), Either::right);

  public static PowerSound of(final Identifier id) {
    return new PowerSound(id, 1.0F, 1.0F, DEFAULT_PITCH_SPREAD);
  }

  public void play(final Entity at) {
    at.getWorld()
        .playSound(
            null,
            at.getX(),
            at.getY(),
            at.getZ(),
            SoundEvent.of(id),
            at.getSoundCategory(),
            volume,
            pitchFor(at.getWorld().getRandom().nextFloat()));
  }

  float pitchFor(final float roll) {
    return Math.clamp(pitch + (roll * 2.0F - 1.0F) * pitchSpread, MIN_PITCH, MAX_PITCH);
  }
}
