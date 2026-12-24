package com.grahambartley.shared.skills.api;

import java.util.List;
import java.util.stream.IntStream;

public final class SkillKeyNames {

  public static final String PAGE = "key.gb_skills.page";
  public static final String SCREEN = "key.gb_skills.screen";

  private static final List<String> POWERS =
      IntStream.rangeClosed(1, PowerBar.SLOTS)
          .mapToObj(key -> "key.gb_skills.power_" + key)
          .toList();

  private SkillKeyNames() {}

  public static String power(final int slot) {
    return POWERS.get(slot);
  }
}
