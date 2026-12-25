package com.grahambartley.shared.guns.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

record GunModel(Map<String, SlotPlace> slots) {

  record SlotPlace(Vec3d at, boolean onMuzzle, Optional<Identifier> standard) {

    static final Codec<SlotPlace> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Vec3d.CODEC.fieldOf("at").forGetter(SlotPlace::at),
                        Codec.BOOL
                            .optionalFieldOf("on_muzzle", false)
                            .forGetter(SlotPlace::onMuzzle),
                        Identifier.CODEC.optionalFieldOf("standard").forGetter(SlotPlace::standard))
                    .apply(instance, SlotPlace::new));
  }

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
