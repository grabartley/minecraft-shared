package com.grahambartley.shared.menus;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MenusModule {

  public static final String MOD_ID = "gb_menus";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private MenusModule() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
