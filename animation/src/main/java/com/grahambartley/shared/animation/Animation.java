package com.grahambartley.shared.animation;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Animation {

  public static final String MOD_ID = "gb_animation";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private Animation() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
