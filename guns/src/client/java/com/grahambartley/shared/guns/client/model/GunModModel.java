package com.grahambartley.shared.guns.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;

record GunModModel(
    PartModel part, Map<Identifier, PartModel> onGuns, Map<Identifier, Identifier> textures) {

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
