package com.grahambartley.shared.guns.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

record SlotPlace(Vec3d at, boolean onMuzzle, Optional<Identifier> standard) {

  static final Codec<SlotPlace> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Vec3d.CODEC.fieldOf("at").forGetter(SlotPlace::at),
                      Codec.BOOL.optionalFieldOf("on_muzzle", false).forGetter(SlotPlace::onMuzzle),
                      Identifier.CODEC.optionalFieldOf("standard").forGetter(SlotPlace::standard))
                  .apply(instance, SlotPlace::new));
}
