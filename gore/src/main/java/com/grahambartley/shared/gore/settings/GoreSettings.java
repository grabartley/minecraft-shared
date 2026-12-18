package com.grahambartley.shared.gore.settings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

public record GoreSettings(
    boolean enabled,
    boolean playersMaimed,
    int severChance,
    int strongBlow,
    int massiveBlow,
    int badlyHurt,
    int bleedSeconds,
    int bleedPulseSeconds) {

  public static final GoreSettings DEFAULT = new GoreSettings(true, true, 15, 15, 50, 35, 60, 3);

  public static final Codec<GoreSettings> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      always(Codec.BOOL, GoreSetting.ENABLED, DEFAULT.enabled)
                          .forGetter(GoreSettings::enabled),
                      always(Codec.BOOL, GoreSetting.PLAYERS_MAIMED, DEFAULT.playersMaimed)
                          .forGetter(GoreSettings::playersMaimed),
                      always(Codec.INT, GoreSetting.SEVER_CHANCE, DEFAULT.severChance)
                          .forGetter(GoreSettings::severChance),
                      always(Codec.INT, GoreSetting.STRONG_BLOW, DEFAULT.strongBlow)
                          .forGetter(GoreSettings::strongBlow),
                      always(Codec.INT, GoreSetting.MASSIVE_BLOW, DEFAULT.massiveBlow)
                          .forGetter(GoreSettings::massiveBlow),
                      always(Codec.INT, GoreSetting.BADLY_HURT, DEFAULT.badlyHurt)
                          .forGetter(GoreSettings::badlyHurt),
                      always(Codec.INT, GoreSetting.BLEED_SECONDS, DEFAULT.bleedSeconds)
                          .forGetter(GoreSettings::bleedSeconds),
                      always(Codec.INT, GoreSetting.BLEED_PULSE_SECONDS, DEFAULT.bleedPulseSeconds)
                          .forGetter(GoreSettings::bleedPulseSeconds))
                  .apply(instance, GoreSettings::new));

  public GoreSettings {
    severChance = GoreSetting.SEVER_CHANCE.clamp(severChance);
    strongBlow = GoreSetting.STRONG_BLOW.clamp(strongBlow);
    massiveBlow = GoreSetting.MASSIVE_BLOW.clamp(massiveBlow);
    badlyHurt = GoreSetting.BADLY_HURT.clamp(badlyHurt);
    bleedSeconds = GoreSetting.BLEED_SECONDS.clamp(bleedSeconds);
    bleedPulseSeconds = GoreSetting.BLEED_PULSE_SECONDS.clamp(bleedPulseSeconds);
  }

  public int get(final GoreSetting setting) {
    return switch (setting) {
      case ENABLED -> enabled ? 1 : 0;
      case PLAYERS_MAIMED -> playersMaimed ? 1 : 0;
      case SEVER_CHANCE -> severChance;
      case STRONG_BLOW -> strongBlow;
      case MASSIVE_BLOW -> massiveBlow;
      case BADLY_HURT -> badlyHurt;
      case BLEED_SECONDS -> bleedSeconds;
      case BLEED_PULSE_SECONDS -> bleedPulseSeconds;
    };
  }

  public GoreSettings with(final GoreSetting setting, final int value) {
    final int kept = setting.clamp(value);
    return new GoreSettings(
        setting == GoreSetting.ENABLED ? kept != 0 : enabled,
        setting == GoreSetting.PLAYERS_MAIMED ? kept != 0 : playersMaimed,
        setting == GoreSetting.SEVER_CHANCE ? kept : severChance,
        setting == GoreSetting.STRONG_BLOW ? kept : strongBlow,
        setting == GoreSetting.MASSIVE_BLOW ? kept : massiveBlow,
        setting == GoreSetting.BADLY_HURT ? kept : badlyHurt,
        setting == GoreSetting.BLEED_SECONDS ? kept : bleedSeconds,
        setting == GoreSetting.BLEED_PULSE_SECONDS ? kept : bleedPulseSeconds);
  }

  private static <T> MapCodec<T> always(
      final Codec<T> codec, final GoreSetting setting, final T fallback) {
    return codec.optionalFieldOf(setting.key()).xmap(value -> value.orElse(fallback), Optional::of);
  }
}
