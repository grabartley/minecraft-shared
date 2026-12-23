package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.SkillsModule;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record LearnRefusal(Identifier id) {

  public static final LearnRefusal SWITCHED_OFF = own("switched_off");
  public static final LearnRefusal UNKNOWN_SKILL = own("unknown_skill");
  public static final LearnRefusal TREE_CLOSED = own("tree_closed");
  public static final LearnRefusal ALREADY_LEARNED = own("already_learned");
  public static final LearnRefusal NEEDS_RANK_BEFORE = own("needs_rank_before");
  public static final LearnRefusal NEEDS_SKILL = own("needs_skill");
  public static final LearnRefusal TOO_FEW_POINTS = own("too_few_points");

  public String translationKey() {
    return id.toTranslationKey("skill_refusal");
  }

  public Text text() {
    return Text.translatable(translationKey());
  }

  private static LearnRefusal own(final String path) {
    return new LearnRefusal(SkillsModule.id(path));
  }
}
