package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.text.TextColor;

public record GunEffects(
    boolean nonLethal,
    Optional<Tracer> tracer,
    Optional<Light> light,
    Optional<Laser> laser,
    Optional<Outline> outline,
    Optional<MuzzleSmoke> muzzleSmoke) {

  private static final Codec<Integer> COLOR =
      TextColor.CODEC.xmap(TextColor::getRgb, TextColor::fromRgb);

  public record Tracer(int ticks, int color) {

    public static final Codec<Tracer> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Codec.intRange(1, 1200)
                            .optionalFieldOf("ticks", 40)
                            .forGetter(Tracer::ticks),
                        COLOR.optionalFieldOf("color", 0xFFB347).forGetter(Tracer::color))
                    .apply(instance, Tracer::new));
  }

  public record Light(int level, double range, double cone) {

    public static final Codec<Light> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Codec.intRange(1, 15).optionalFieldOf("level", 12).forGetter(Light::level),
                        Codec.doubleRange(1.0, 64.0)
                            .optionalFieldOf("range", 16.0)
                            .forGetter(Light::range),
                        Codec.doubleRange(1.0, 90.0)
                            .optionalFieldOf("cone", 20.0)
                            .forGetter(Light::cone))
                    .apply(instance, Light::new));
  }

  public record Laser(double range, double seenFrom, int color) {

    public static final Codec<Laser> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Codec.doubleRange(1.0, 128.0)
                            .optionalFieldOf("range", 64.0)
                            .forGetter(Laser::range),
                        Codec.doubleRange(0.0, 64.0)
                            .optionalFieldOf("seen_from", 16.0)
                            .forGetter(Laser::seenFrom),
                        COLOR.optionalFieldOf("color", 0xFF2020).forGetter(Laser::color))
                    .apply(instance, Laser::new));
  }

  public record Outline(double range) {

    public static final Codec<Outline> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Codec.doubleRange(1.0, 128.0)
                            .optionalFieldOf("range", 16.0)
                            .forGetter(Outline::range))
                    .apply(instance, Outline::new));
  }

  public static final GunEffects NONE =
      new GunEffects(
          false,
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty());

  public static final Codec<GunEffects> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.BOOL
                          .optionalFieldOf("non_lethal", false)
                          .forGetter(GunEffects::nonLethal),
                      Tracer.CODEC.optionalFieldOf("tracer").forGetter(GunEffects::tracer),
                      Light.CODEC.optionalFieldOf("light").forGetter(GunEffects::light),
                      Laser.CODEC.optionalFieldOf("laser").forGetter(GunEffects::laser),
                      Outline.CODEC.optionalFieldOf("outline").forGetter(GunEffects::outline),
                      MuzzleSmoke.CODEC
                          .optionalFieldOf("muzzle_smoke")
                          .forGetter(GunEffects::muzzleSmoke))
                  .apply(instance, GunEffects::new));

  public GunEffects then(final GunEffects later) {
    return new GunEffects(
        nonLethal || later.nonLethal,
        later.tracer.or(() -> tracer),
        later.light.or(() -> light),
        later.laser.or(() -> laser),
        later.outline.or(() -> outline),
        later.muzzleSmoke.or(() -> muzzleSmoke));
  }
}
