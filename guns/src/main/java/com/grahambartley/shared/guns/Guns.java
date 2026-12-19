package com.grahambartley.shared.guns;

import net.minecraft.util.Identifier;

public final class Guns {

  public static final String MOD_ID = "gb_guns";

  private Guns() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
