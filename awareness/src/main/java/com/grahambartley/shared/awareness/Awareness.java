package com.grahambartley.shared.awareness;

import net.minecraft.util.Identifier;

public final class Awareness {

  public static final String MOD_ID = "gb_awareness";

  private Awareness() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
