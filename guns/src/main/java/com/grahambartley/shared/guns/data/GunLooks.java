package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.Guns;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record GunLooks(
    Identifier flashTexture,
    Optional<Vec3d> barrel,
    Optional<Identifier> casing,
    GunEffects effects) {

  public static final GunLooks DEFAULTS =
      new GunLooks(
          Guns.id("textures/effect/muzzle_flash.png"),
          Optional.empty(),
          Optional.empty(),
          GunEffects.NONE);

  public static final MapCodec<GunLooks> CODEC =
      RecordCodecBuilder.mapCodec(
          instance ->
              instance
                  .group(
                      Identifier.CODEC
                          .optionalFieldOf("flash_texture", DEFAULTS.flashTexture())
                          .forGetter(GunLooks::flashTexture),
                      Vec3d.CODEC.optionalFieldOf("barrel").forGetter(GunLooks::barrel),
                      Identifier.CODEC.optionalFieldOf("casing").forGetter(GunLooks::casing),
                      GunEffects.CODEC
                          .optionalFieldOf("effects", GunEffects.NONE)
                          .forGetter(GunLooks::effects))
                  .apply(instance, GunLooks::new));
}
