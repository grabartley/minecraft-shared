package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.skills.MinecraftBootstrapExtension;
import com.grahambartley.shared.skills.TestData;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillDataTest {

  @Test
  @DisplayName("Branches come in their order and skills by column, then row")
  void order() {
    final SkillData data =
        new TestData()
            .tree("tree", "{pool:'test:pool'}")
            .branch("a", "{tree:'test:tree',order:2}")
            .branch("b", "{tree:'test:tree',order:1}")
            .branch("c", "{tree:'test:tree',order:1}")
            .skillIn("a", "last", 1, 0)
            .skillIn("a", "second", 0, 1)
            .skillIn("a", "first", 0, 0)
            .build();
    assertEquals(List.of(id("b"), id("c"), id("a")), List.copyOf(data.branches().keySet()));
    assertEquals(
        List.of(id("first"), id("second"), id("last")), List.copyOf(data.skills().keySet()));
  }

  @Test
  @DisplayName("A skill leads to its branch and tree, and to nothing when they are missing")
  void lookups() {
    final SkillData data =
        TestData.oneBranch().skill("a", 0, 0).skillIn("gone", "lost", 0, 0).build();
    final Skill skill = data.skill(id("a")).orElseThrow();
    assertSame(data.branch(id("branch")).orElseThrow(), data.branchOf(skill).orElseThrow());
    assertSame(data.tree(id("tree")).orElseThrow(), data.treeOf(skill).orElseThrow());
    assertEquals(Optional.empty(), data.treeOf(data.skill(id("lost")).orElseThrow()));
    assertEquals(Optional.empty(), data.skill(id("nothing")));
  }

  @Test
  @DisplayName("Problems are listed for a mod's own tests")
  void problems() {
    assertEquals(List.of(), TestData.oneBranch().skill("a", 0, 0).build().problems());
    assertEquals(1, TestData.oneBranch().skill("a", 1, 0).build().problems().size());
  }
}
