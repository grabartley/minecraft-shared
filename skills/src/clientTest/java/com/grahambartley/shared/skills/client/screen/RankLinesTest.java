package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class RankLinesTest {

  @Test
  @DisplayName("A rank's lines carry the numbers of its own data, gains and losses alike")
  void attributes() {
    final Skill skill =
        skill(
            "{cost:1,attributes:[{attribute:'minecraft:generic.max_health',amount:4}]}",
            "{cost:1,attributes:[{attribute:'minecraft:generic.max_health',amount:6.5},"
                + "{attribute:'minecraft:generic.movement_speed',amount:-0.15,"
                + "operation:'add_multiplied_base'}]}");
    assertEquals(List.of("+4 Max Health"), shown(skill, 1));
    assertEquals(List.of("+6.5 Max Health", "-15% Speed"), shown(skill, 2));
  }

  @Test
  @DisplayName("A modifier that changes nothing has no line")
  void nothing() {
    assertEquals(
        List.of(),
        shown(skill("{cost:1,attributes:[{attribute:'minecraft:generic.armor',amount:0}]}"), 1));
  }

  @Test
  @DisplayName("A value shows only when its mod has a line for it")
  void untranslatedValue() {
    assertEquals(List.of(), shown(skill("{cost:1,values:{'test:hidden':3}}"), 1));
  }

  @Test
  @DisplayName("A value's line gets the plain number first and the percentage second")
  void value() {
    final Text line = RankLines.value(id("quiet"), 0.25);
    assertEquals("skill_value.test.quiet", ScreenData.key(line));
    assertEquals(List.of("0.25", "25"), ScreenData.values(line));
  }

  @Test
  @DisplayName("Numbers keep two decimals at most and no trailing zeroes")
  void number() {
    assertEquals("3", RankLines.number(3.0));
    assertEquals("0.13", RankLines.number(0.126));
  }

  private static List<String> shown(final Skill skill, final int rank) {
    return RankLines.of(skill, rank).stream().map(Text::getString).toList();
  }

  private static Skill skill(final String... ranks) {
    return parse(
        Skill.CODEC,
        "{branch:'test:branch',icon:'test:icon',column:0,row:0,ranks:["
            + String.join(",", ranks)
            + "]}");
  }
}
