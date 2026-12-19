package com.grahambartley.shared.config;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Config {

  public static final String MOD_ID = "grahambartley_config";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private Config() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }

  public static String key(final String path) {
    return MOD_ID + "." + path;
  }
}
