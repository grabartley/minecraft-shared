package com.grahambartley.shared.guns.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

record PartModel(Optional<Identifier> model, Vec3d movesMuzzle) {

  static final MapCodec<PartModel> MAP_CODEC =
      RecordCodecBuilder.mapCodec(
          instance ->
              instance
                  .group(
                      Identifier.CODEC.optionalFieldOf("model").forGetter(PartModel::model),
                      Vec3d.CODEC
                          .optionalFieldOf("moves_muzzle", Vec3d.ZERO)
                          .forGetter(PartModel::movesMuzzle))
                  .apply(instance, PartModel::new));

  static final Codec<PartModel> CODEC = MAP_CODEC.codec();
}
