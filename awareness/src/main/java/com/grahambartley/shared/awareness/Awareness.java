package com.grahambartley.shared.awareness;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Awareness {

  public static final String MOD_ID = "gb_awareness";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private Awareness() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
