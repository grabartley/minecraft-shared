package com.grahambartley.shared.skills;

import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkillsModule {

  public static final String MOD_ID = "gb_skills";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private SkillsModule() {}

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
