package com.grahambartley.shared.grapple;

import net.minecraft.util.Identifier;

public final class Grapple {

  public static final String MOD_ID = "gb_grapple";

  private Grapple() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
