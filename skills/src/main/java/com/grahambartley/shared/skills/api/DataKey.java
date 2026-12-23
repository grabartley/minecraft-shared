package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import java.util.Objects;
import net.minecraft.util.Identifier;

public final class DataKey<T> {

  private final Identifier id;
  private final Codec<T> codec;

  private DataKey(final Identifier id, final Codec<T> codec) {
    this.id = Objects.requireNonNull(id, "id");
    this.codec = Objects.requireNonNull(codec, "codec");
  }

  public static <T> DataKey<T> of(final Identifier id, final Codec<T> codec) {
    return new DataKey<>(id, codec);
  }

  public Identifier id() {
    return id;
  }

  public Codec<T> codec() {
    return codec;
  }

  @Override
  public String toString() {
    return id.toString();
  }
}
