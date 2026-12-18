package com.grahambartley.shared.gore;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Gore {

  public static final String MOD_ID = "grahambartley_gore";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private Gore() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
