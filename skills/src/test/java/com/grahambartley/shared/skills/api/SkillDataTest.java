package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.learned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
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
  @DisplayName("A tree is complete once every skill a player can learn in it is at its last rank")
  void treeComplete() {
    final String twoRanks = ",icon:'test:i',column:0,row:0,ranks:[{cost:1},{cost:1}]}";
    final SkillData data =
        TestData.oneBranch()
            .branch("shut", "{tree:'test:tree',learnable:false}")
            .tree("other", "{pool:'test:pool'}")
            .branch("elsewhere", "{tree:'test:other'}")
            .skill("a", "{branch:'test:branch'" + twoRanks)
            .skill("b", 0, 1)
            .skillIn("shut", "closed", 0, 0)
            .skillIn("elsewhere", "c", 0, 0)
            .build();
    assertFalse(data.isTreeComplete(id("tree"), learned(PoolProgress.EMPTY, "a", "a")));
    assertFalse(data.isTreeComplete(id("tree"), learned(PoolProgress.EMPTY, "a", "b", "c")));
    assertTrue(data.isTreeComplete(id("tree"), learned(PoolProgress.EMPTY, "a", "a", "b")));
  }

  @Test
  @DisplayName("A tree with nothing to learn, or that is not loaded, is never complete")
  void emptyTree() {
    final SkillData data =
        TestData.oneBranch()
            .branch("lost", "{tree:'test:gone'}")
            .skillIn("lost", "a", 0, 0)
            .build();
    assertFalse(data.isTreeComplete(id("tree"), PoolProgress.EMPTY));
    assertFalse(data.isTreeComplete(id("gone"), learned(PoolProgress.EMPTY, "a")));
  }

  @Test
  @DisplayName("Problems are listed for a mod's own tests")
  void problems() {
    assertEquals(List.of(), TestData.oneBranch().skill("a", 0, 0).build().problems());
    assertEquals(1, TestData.oneBranch().skill("a", 1, 0).build().problems().size());
  }
}
