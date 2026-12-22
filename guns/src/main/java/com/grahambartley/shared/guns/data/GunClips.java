package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.animation.api.Clip;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.Optional;

public record GunClips(Map<GunClip, Clip> authored) {

  public static final GunClips NONE = new GunClips(Map.of());

  public static final Codec<GunClips> CODEC =
      Codec.unboundedMap(GunClip.CODEC, Clip.CODEC).xmap(GunClips::new, GunClips::authored);

  public GunClips {
    authored = Map.copyOf(authored);
  }

  public Optional<Clip> find(final GunClip clip) {
    return Optional.ofNullable(authored.get(clip)).or(() -> clip.standIn().flatMap(this::find));
  }
}
