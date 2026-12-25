package com.grahambartley.shared.skills.effect;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.SkillRank;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillModifiersTest {

  @Test
  @DisplayName("Each modifier of a skill has an id of its own that stays the same between ranks")
  void ids() {
    final SkillRank rank =
        parse(
            SkillRank.CODEC,
            "{cost:1,attributes:[{attribute:'minecraft:generic.armor',amount:1},"
                + "{attribute:'minecraft:generic.armor',amount:2}]}");
    assertEquals(
        Map.of(
            SkillsModule.id("test/path/tough/0"),
            rank.attributes().get(0),
            SkillsModule.id("test/path/tough/1"),
            rank.attributes().get(1)),
        SkillModifiers.wanted(Map.of(id("path/tough"), rank)));
  }
}
