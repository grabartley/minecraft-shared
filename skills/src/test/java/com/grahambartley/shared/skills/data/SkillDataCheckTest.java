package com.grahambartley.shared.skills.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillDataCheckTest {

  private static void expect(final TestData data, final String... problems) {
    assertEquals(List.of(problems), SkillDataCheck.problems(data.build()));
  }

  @Test
  @DisplayName("A well made tree has no problems")
  void clean() {
    expect(
        TestData.oneBranch()
            .skill("a", 0, 0)
            .skill("b", 1, 0, "a")
            .skill("c", 1, 1, "a")
            .skill("d", 2, 0, "b", "c"));
  }

  @Test
  @DisplayName("A tree with a pool or condition nobody registered")
  void unknownPoolAndCondition() {
    expect(
        new TestData().tree("tree", "{pool:'test:nope',condition:'test:never'}"),
        "test:tree uses unknown pool test:nope",
        "test:tree uses unknown condition test:never");
  }

  @Test
  @DisplayName("A branch in an unknown tree")
  void unknownTree() {
    expect(
        new TestData().branch("branch", "{tree:'test:nope'}"),
        "test:branch is in unknown tree test:nope");
  }

  @Test
  @DisplayName("A skill in an unknown branch")
  void unknownBranch() {
    expect(
        TestData.oneBranch().skillIn("nope", "a", 0, 0), "test:a is in unknown branch test:nope");
  }

  @ParameterizedTest
  @CsvSource({"nope, test:a needs unknown skill test:nope", "a, test:a needs itself"})
  @DisplayName("A skill that needs an unknown skill or itself")
  void badNeed(final String need, final String problem) {
    expect(TestData.oneBranch().skill("a", 1, 0, need), problem);
  }

  @Test
  @DisplayName("Skills that need each other are one problem, without the skill that only leads in")
  void loop() {
    expect(
        TestData.oneBranch()
            .skill("a", 0, 0, "c")
            .skill("b", 1, 0, "a")
            .skill("c", 2, 0, "b")
            .skill("d", 3, 0, "c"),
        "skills need each other in a loop: [test:a, test:b, test:c]");
  }

  @Test
  @DisplayName("A need from another tree")
  void otherTree() {
    expect(
        TestData.oneBranch()
            .tree("other", "{pool:'test:pool'}")
            .branch("far", "{tree:'test:other'}")
            .skill("a", 0, 0)
            .skillIn("far", "b", 1, 0, "a"),
        "test:b needs test:a from another tree");
  }

  @Test
  @DisplayName("A need from another branch of the same tree is fine and does not move the skill")
  void otherBranch() {
    expect(
        TestData.oneBranch()
            .branch("near", "{tree:'test:tree'}")
            .skill("a", 0, 0)
            .skill("b", 1, 0, "a")
            .skillIn("near", "c", 0, 0, "b"));
  }

  @Test
  @DisplayName("Two skills in one place, but not in the same place of two branches")
  void samePlace() {
    expect(
        TestData.oneBranch()
            .branch("near", "{tree:'test:tree'}")
            .skill("a", 0, 3)
            .skill("b", 0, 3)
            .skillIn("near", "c", 0, 3),
        "test:b is in the same place as test:a: column 0, row 3 of test:branch");
  }

  @Test
  @DisplayName("A skill that is not one column right of the deepest skill it needs")
  void wrongColumn() {
    expect(
        TestData.oneBranch()
            .skill("a", 0, 0)
            .skill("b", 1, 0, "a")
            .skill("c", 1, 1, "a", "b")
            .skill("d", 1, 2),
        "test:c is in column 1, but the skills it needs put it in column 2",
        "test:d is in column 1, but the skills it needs put it in column 0");
  }

  @Test
  @DisplayName("A line that runs through a skill")
  void blocked() {
    expect(
        TestData.oneBranch()
            .skill("a", 0, 0)
            .skill("b", 0, 1)
            .skill("c", 1, 0, "b")
            .skill("d", 2, 2, "a", "c"),
        "the line from test:b to test:c touches the line from test:a to test:d",
        "test:c sits on the line from test:a to test:d");
  }

  @Test
  @DisplayName("Two lines that cross")
  void crossing() {
    expect(
        TestData.oneBranch()
            .skill("a", 0, 0)
            .skill("b", 0, 1)
            .skill("c", 1, 1, "a")
            .skill("d", 1, 0, "b"),
        "the line from test:a to test:c touches the line from test:b to test:d");
  }

  @Test
  @DisplayName("Lines that share an end may touch")
  void joined() {
    expect(
        TestData.oneBranch()
            .skill("a", 0, 1)
            .skill("b", 1, 0, "a")
            .skill("c", 1, 1, "a")
            .skill("d", 1, 2, "a")
            .skill("e", 2, 1, "b", "c", "d"));
  }

  @Test
  @DisplayName("A power with a time or sound that nothing uses")
  void unusedPowerParts() {
    expect(
        TestData.oneBranch().power("a", 0, ",cast_ticks:10").power("b", 1, ",end_sound:'test:x'"),
        "test:a has cast_ticks and no clip",
        "test:b has an end_sound and no last_ticks");
  }
}
