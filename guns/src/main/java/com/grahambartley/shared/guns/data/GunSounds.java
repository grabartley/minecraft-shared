package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;

public record GunSounds(
    Optional<Identifier> shot,
    Optional<Identifier> farShot,
    Optional<Identifier> suppressedShot,
    Optional<Identifier> click,
    Optional<Identifier> misfire,
    Optional<Identifier> jam,
    Optional<Identifier> unjam,
    Optional<Identifier> cycle,
    Optional<Identifier> charge,
    Optional<Identifier> clean,
    Optional<Identifier> interrupt,
    FeelSounds feel) {

  public static final GunSounds NONE =
      new GunSounds(
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          Optional.empty(),
          FeelSounds.DEFAULTS);

  public static final Codec<GunSounds> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.optionalFieldOf("shot").forGetter(GunSounds::shot),
                      Identifier.CODEC.optionalFieldOf("far_shot").forGetter(GunSounds::farShot),
                      Identifier.CODEC
                          .optionalFieldOf("suppressed_shot")
                          .forGetter(GunSounds::suppressedShot),
                      Identifier.CODEC.optionalFieldOf("click").forGetter(GunSounds::click),
                      Identifier.CODEC.optionalFieldOf("misfire").forGetter(GunSounds::misfire),
                      Identifier.CODEC.optionalFieldOf("jam").forGetter(GunSounds::jam),
                      Identifier.CODEC.optionalFieldOf("unjam").forGetter(GunSounds::unjam),
                      Identifier.CODEC.optionalFieldOf("cycle").forGetter(GunSounds::cycle),
                      Identifier.CODEC.optionalFieldOf("charge").forGetter(GunSounds::charge),
                      Identifier.CODEC.optionalFieldOf("clean").forGetter(GunSounds::clean),
                      Identifier.CODEC.optionalFieldOf("interrupt").forGetter(GunSounds::interrupt),
                      FeelSounds.CODEC.forGetter(GunSounds::feel))
                  .apply(instance, GunSounds::new));
}
