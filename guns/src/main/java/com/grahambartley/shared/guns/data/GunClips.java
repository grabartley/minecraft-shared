package com.grahambartley.shared.guns.data;

import static com.grahambartley.shared.guns.Guns.id;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.guns.api.Hands;
import com.mojang.serialization.Codec;
import java.util.Map;

public record GunClips(Map<GunClip, Clip> named) {

  public static final GunClips NONE = new GunClips(Map.of());

  public static final Codec<GunClips> CODEC =
      Codec.unboundedMap(GunClip.CODEC, Clip.CODEC).xmap(GunClips::new, GunClips::named);

  public GunClips {
    named = Map.copyOf(named);
  }

  Clip of(final GunClip clip, final Hands hands) {
    final Clip own = named.get(clip);
    return own == null ? builtIn(hands, clip.asString()) : own;
  }

  boolean names(final GunClip clip) {
    return named.containsKey(clip);
  }

  private static Clip builtIn(final Hands hands, final String name) {
    return new Clip(
        id(
            switch (hands) {
              case ONE -> "one_handed";
              case TWO -> "two_handed";
            }),
        name);
  }
}
