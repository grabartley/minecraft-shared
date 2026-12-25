package com.grahambartley.shared.skills.data;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillLineTest {

  private static Skill at(final int column, final int row) {
    return TestData.oneBranch().skill("x", column, row).build().skill(id("x")).orElseThrow();
  }

  private static SkillLine line(
      final String name, final int column, final int row, final int toColumn, final int toRow) {
    return new SkillLine(
        id(name + "_from"), at(column, row), id(name + "_to"), at(toColumn, toRow));
  }

  @DisplayName("A line runs along its first skill's row and changes row only in its last gap")
  @ParameterizedTest(name = "{0},{1} to {2},{3} and {4},{5} to {6},{7}: {8}")
  @CsvSource({
    "0,0,3,2, 0,1,1,1, false",
    "0,0,3,2, 2,1,3,1, true",
    "0,0,3,2, 1,0,2,1, true",
    "0,0,1,0, 0,1,1,1, false",
    "0,0,1,1, 0,1,1,2, true",
    "0,0,1,1, 1,0,2,1, false",
    "0,2,2,0, 0,1,2,1, true",
  })
  void touches(
      final int a,
      final int b,
      final int c,
      final int d,
      final int e,
      final int f,
      final int g,
      final int h,
      final boolean touches) {
    final SkillLine one = line("one", a, b, c, d);
    final SkillLine two = line("two", e, f, g, h);
    assertEquals(touches, one.touches(two));
    assertEquals(touches, two.touches(one));
  }

  @DisplayName("Only a skill on the first row, between the two ends, blocks a line")
  @ParameterizedTest
  @CsvSource({"0,0,false", "1,0,true", "2,0,true", "3,0,false", "1,1,false", "2,2,false"})
  void blocks(final int column, final int row, final boolean blocks) {
    assertEquals(blocks, line("one", 0, 0, 3, 2).isBlockedBy(at(column, row)));
  }
}
