package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.HitMark;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.util.Identifier;

public record FeelSounds(
    Identifier enclosedEcho,
    Identifier openEcho,
    Identifier casing,
    Map<ImpactKind, Identifier> impacts,
    Identifier hit,
    Identifier headshot,
    Identifier kill,
    Identifier nearMiss) {

  public static final FeelSounds DEFAULTS =
      new FeelSounds(
          Guns.id("echo.enclosed"),
          Guns.id("echo.open"),
          Guns.id("casing"),
          Map.of(),
          Guns.id("hit"),
          Guns.id("headshot"),
          Guns.id("kill"),
          Guns.id("near_miss"));

  public static final MapCodec<FeelSounds> CODEC =
      RecordCodecBuilder.mapCodec(
          instance ->
              instance
                  .group(
                      sound("enclosed_echo", FeelSounds::enclosedEcho),
                      sound("open_echo", FeelSounds::openEcho),
                      sound("casing", FeelSounds::casing),
                      Codec.unboundedMap(ImpactKind.CODEC, Identifier.CODEC)
                          .optionalFieldOf("impacts", Map.of())
                          .forGetter(FeelSounds::impacts),
                      sound("hit", FeelSounds::hit),
                      sound("headshot", FeelSounds::headshot),
                      sound("kill", FeelSounds::kill),
                      sound("near_miss", FeelSounds::nearMiss))
                  .apply(instance, FeelSounds::new));

  public FeelSounds {
    impacts = Map.copyOf(impacts);
  }

  private static RecordCodecBuilder<FeelSounds, Identifier> sound(
      final String key, final Function<FeelSounds, Identifier> getter) {
    return RecordCodecBuilder.of(
        getter, Identifier.CODEC.optionalFieldOf(key, getter.apply(DEFAULTS)));
  }

  public Identifier impact(final ImpactKind kind) {
    return impacts.getOrDefault(kind, Guns.id("impact." + kind.asString()));
  }

  public Identifier mark(final HitMark mark) {
    return switch (mark) {
      case HIT -> hit;
      case HEADSHOT -> headshot;
      case KILL -> kill;
    };
  }

  public Identifier echo(final boolean enclosed) {
    return enclosed ? enclosedEcho : openEcho;
  }
}
