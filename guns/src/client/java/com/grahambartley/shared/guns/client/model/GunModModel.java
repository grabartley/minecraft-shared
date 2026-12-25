package com.grahambartley.shared.guns.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

record GunModModel(
    PartModel part, Map<Identifier, PartModel> onGuns, Map<Identifier, Identifier> textures) {

  record PartModel(Optional<Identifier> model, Optional<Vec3d> movesMuzzle) {

    static final MapCodec<PartModel> MAP_CODEC =
        RecordCodecBuilder.mapCodec(
            instance ->
                instance
                    .group(
                        Identifier.CODEC.optionalFieldOf("model").forGetter(PartModel::model),
                        Vec3d.CODEC
                            .optionalFieldOf("moves_muzzle")
                            .forGetter(PartModel::movesMuzzle))
                    .apply(instance, PartModel::new));

    static final Codec<PartModel> CODEC = MAP_CODEC.codec();

    PartModel orElse(final PartModel other) {
      return new PartModel(model.or(other::model), movesMuzzle.or(other::movesMuzzle));
    }

    Vec3d muzzleMove() {
      return movesMuzzle.orElse(Vec3d.ZERO);
    }
  }

  static final Codec<GunModModel> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      PartModel.MAP_CODEC.forGetter(GunModModel::part),
                      Codec.unboundedMap(Identifier.CODEC, PartModel.CODEC)
                          .optionalFieldOf("on_guns", Map.of())
                          .forGetter(GunModModel::onGuns),
                      Codec.unboundedMap(Identifier.CODEC, Identifier.CODEC)
                          .optionalFieldOf("textures", Map.of())
                          .forGetter(GunModModel::textures))
                  .apply(instance, GunModModel::new));

  PartModel on(final Identifier gun) {
    return onGuns.getOrDefault(gun, part).orElse(part);
  }

  Stream<Identifier> models() {
    return Stream.concat(Stream.of(part), onGuns.values().stream())
        .flatMap(each -> each.model().stream());
  }
}
