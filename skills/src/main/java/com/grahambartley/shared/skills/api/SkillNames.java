package com.grahambartley.shared.skills.api;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

public final class SkillNames {

  private SkillNames() {}

  public static MutableText skill(final Identifier skill) {
    return Text.translatable(Util.createTranslationKey("skill", skill));
  }

  public static MutableText branch(final Identifier branch) {
    return Text.translatable(Util.createTranslationKey("skill_branch", branch));
  }

  public static String descriptionKey(final Identifier skill) {
    return Util.createTranslationKey("skill", skill) + ".description";
  }

  public static String valueKey(final Identifier value) {
    return Util.createTranslationKey("skill_value", value);
  }
}
