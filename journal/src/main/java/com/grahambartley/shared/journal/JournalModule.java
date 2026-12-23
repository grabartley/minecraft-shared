package com.grahambartley.shared.journal;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class JournalModule {

  public static final String MOD_ID = "gb_journal";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private JournalModule() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
