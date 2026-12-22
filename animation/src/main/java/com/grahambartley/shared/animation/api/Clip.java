package com.grahambartley.shared.animation.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.util.Identifier;

public record Clip(Identifier set, String name) {

  public static final Codec<Clip> CODEC = Codec.STRING.comapFlatMap(Clip::parse, Clip::toString);

  private static final char SEPARATOR = '#';

  public Clip {
    if (name.isEmpty() || name.indexOf(SEPARATOR) >= 0) {
      throw new IllegalArgumentException("Not a clip name: '" + name + "'");
    }
  }

  public Identifier file() {
    return set.withPath(path -> "animations/" + path + ".animation.json");
  }

  @Override
  public String toString() {
    return set.toString() + SEPARATOR + name;
  }

  private static DataResult<Clip> parse(final String text) {
    final int split = text.indexOf(SEPARATOR);
    final Identifier set = split < 0 ? null : Identifier.tryParse(text.substring(0, split));
    final String name = text.substring(split + 1);
    return set == null || name.isEmpty() || name.indexOf(SEPARATOR) >= 0
        ? DataResult.error(() -> "Not a clip, which looks like 'mod:file#clip': '" + text + "'")
        : DataResult.success(new Clip(set, name));
  }
}
