package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillTest {

  private static final String PLACE = "branch:'test:b',icon:'test:i',column:1,row:2";

  @Test
  @DisplayName("A skill file with every part is read")
  void full() {
    final Skill skill =
        parse(
            Skill.CODEC,
            "{"
                + PLACE
                + ",requires:['test:a'],extra:{'test:x':1},ranks:[{cost:1,"
                + "attributes:[{attribute:'minecraft:generic.max_health',amount:4},"
                + "{attribute:'minecraft:generic.armor',amount:0.1,"
                + "operation:'add_multiplied_total'}],values:{'test:quiet':0.25}},{cost:2}]}");
    assertEquals(id("b"), skill.branch());
    assertEquals(id("i"), skill.icon());
    assertEquals(1, skill.column());
    assertEquals(2, skill.row());
    assertEquals(List.of(id("a")), skill.requires());
    assertEquals(2, skill.maxRank());
    final SkillRank first = skill.rank(1).orElseThrow();
    assertEquals(
        List.of(
            new SkillModifier(
                EntityAttributes.GENERIC_MAX_HEALTH,
                4.0,
                EntityAttributeModifier.Operation.ADD_VALUE),
            new SkillModifier(
                EntityAttributes.GENERIC_ARMOR,
                0.1,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)),
        first.attributes());
    assertEquals(Map.of(id("quiet"), 0.25), first.values());
  }

  @Test
  @DisplayName("A rank past the last reads as the last, and rank 0 as nothing")
  void ranks() {
    final Skill skill = parse(Skill.CODEC, "{" + PLACE + ",ranks:[{cost:1},{cost:2}]}");
    assertEquals(Optional.empty(), skill.rank(0));
    assertEquals(1, skill.rank(1).orElseThrow().cost());
    assertEquals(2, skill.rank(2).orElseThrow().cost());
    assertEquals(2, skill.rank(3).orElseThrow().cost());
  }

  @DisplayName("A skill has 1 to 3 ranks, each with a cost of 0 or more")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[]",
        "[{cost:1},{cost:1},{cost:1},{cost:1}]",
        "[{cost:-1}]",
        "[{}]",
      })
  void badRanks(final String ranks) {
    assertThrows(
        IllegalStateException.class,
        () -> parse(Skill.CODEC, "{" + PLACE + ",ranks:" + ranks + "}"));
  }

  @Test
  @DisplayName("A skill may carry a power")
  void power() {
    TestEffect.TYPE.id();
    final String start = "{" + PLACE + ",ranks:[{cost:1}]";
    assertEquals(Optional.empty(), parse(Skill.CODEC, start + "}").power());
    assertEquals(
        40,
        parse(Skill.CODEC, start + ",power:{cooldown_ticks:40,effects:[" + TestEffect.JSON + "]}}")
            .power()
            .orElseThrow()
            .cooldownTicks());
  }
}
