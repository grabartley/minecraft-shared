package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillNamesTest {

  private static final Identifier ID = Identifier.of("mod", "night/claws");

  @Test
  @DisplayName("Keys are made from the id, with dots for its folders")
  void keys() {
    assertEquals(Text.translatable("skill.mod.night.claws"), SkillNames.skill(ID));
    assertEquals(Text.translatable("skill_branch.mod.night.claws"), SkillNames.branch(ID));
    assertEquals("skill.mod.night.claws.description", SkillNames.descriptionKey(ID));
    assertEquals("skill_value.mod.night.claws", SkillNames.valueKey(ID));
  }
}
