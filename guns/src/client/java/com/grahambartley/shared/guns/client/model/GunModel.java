package com.grahambartley.shared.guns.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;

record GunModel(Map<String, SlotPlace> slots) {

  static final Codec<GunModel> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.unboundedMap(Codec.STRING, SlotPlace.CODEC)
                          .fieldOf("slots")
                          .forGetter(GunModel::slots))
                  .apply(instance, GunModel::new));

  GunModel {
    slots = Collections.unmodifiableMap(new TreeMap<>(slots));
  }

  Stream<Identifier> models() {
    return slots.values().stream().flatMap(place -> place.standard().stream());
  }
}
