package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.animation.api.Clip;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class Power {

  public static final int MAX_TICKS = 72_000;
  public static final int MAX_EFFECTS = 8;
  public static final int DEFAULT_CHOICE_TICKS = 200;

  public static final Codec<Power> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      PowerEffectType.EFFECT_CODEC
                          .listOf(1, MAX_EFFECTS)
                          .fieldOf("effects")
                          .forGetter(Power::effects),
                      ticks("cooldown_ticks", 0).forGetter(Power::cooldownTicks),
                      ticks("cast_ticks", 0).forGetter(Power::castTicks),
                      ticks("last_ticks", 0).forGetter(Power::lastTicks),
                      Codec.intRange(1, MAX_TICKS)
                          .optionalFieldOf("choice_ticks", DEFAULT_CHOICE_TICKS)
                          .forGetter(Power::choiceTicks),
                      Clip.CODEC.optionalFieldOf("clip").forGetter(Power::clip),
                      PowerSound.CODEC.optionalFieldOf("sound").forGetter(Power::sound),
                      PowerSound.CODEC.optionalFieldOf("end_sound").forGetter(Power::endSound),
                      Identifier.CODEC.optionalFieldOf("cue").forGetter(Power::cue),
                      ExtraData.CODEC
                          .optionalFieldOf("extra", ExtraData.EMPTY)
                          .forGetter(Power::extra))
                  .apply(instance, Power::new));

  private final List<PowerEffect> effects;
  private final int cooldownTicks;
  private final int castTicks;
  private final int lastTicks;
  private final int choiceTicks;
  private final Optional<Clip> clip;
  private final Optional<PowerSound> sound;
  private final Optional<PowerSound> endSound;
  private final Optional<Identifier> cue;
  private final ExtraData extra;

  private Power(
      final List<PowerEffect> effects,
      final int cooldownTicks,
      final int castTicks,
      final int lastTicks,
      final int choiceTicks,
      final Optional<Clip> clip,
      final Optional<PowerSound> sound,
      final Optional<PowerSound> endSound,
      final Optional<Identifier> cue,
      final ExtraData extra) {
    this.effects = List.copyOf(effects);
    this.cooldownTicks = cooldownTicks;
    this.castTicks = castTicks;
    this.lastTicks = lastTicks;
    this.choiceTicks = choiceTicks;
    this.clip = clip;
    this.sound = sound;
    this.endSound = endSound;
    this.cue = cue;
    this.extra = extra;
  }

  public List<PowerEffect> effects() {
    return effects;
  }

  public <E extends PowerEffect> Optional<E> effect(final Class<E> type) {
    return effects.stream().filter(type::isInstance).map(type::cast).findFirst();
  }

  public int cooldownTicks() {
    return cooldownTicks;
  }

  public int castTicks() {
    return castTicks;
  }

  public int lastTicks() {
    return lastTicks;
  }

  public int choiceTicks() {
    return choiceTicks;
  }

  public Optional<Clip> clip() {
    return clip;
  }

  public Optional<PowerSound> sound() {
    return sound;
  }

  public Optional<PowerSound> endSound() {
    return endSound;
  }

  public Optional<Identifier> cue() {
    return cue;
  }

  public ExtraData extra() {
    return extra;
  }

  private static MapCodec<Integer> ticks(final String name, final int otherwise) {
    return Codec.intRange(0, MAX_TICKS).optionalFieldOf(name, otherwise);
  }
}
