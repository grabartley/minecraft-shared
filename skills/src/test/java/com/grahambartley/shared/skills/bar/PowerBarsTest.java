package com.grahambartley.shared.skills.bar;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class PowerBarsTest {

  private static final SkillData DATA =
      TestData.oneBranch()
          .power("a", 0, "")
          .power("b", 1, "")
          .skill("plain", 0, 2)
          .tree("other", "{pool:'test:other_pool'}")
          .branch("far", "{tree:'test:other'}")
          .powerIn("far", "elsewhere", 0, "")
          .build();
  private static final SkillPool FIRST = pool("pages_a");
  private static final SkillPool SECOND = pool("pages_b");
  private static final SkillPool NO_POWERS = pool("pages_c");
  private static final SkillData PAGES =
      new TestData()
          .tree("one", "{pool:'test:pages_a'}")
          .tree("two", "{pool:'test:pages_b'}")
          .tree("three", "{pool:'test:pages_c'}")
          .branch("one", "{tree:'test:one'}")
          .branch("two", "{tree:'test:two'}")
          .branch("three", "{tree:'test:three'}")
          .powerIn("one", "a", 0, "")
          .powerIn("two", "b", 0, "")
          .skillIn("three", "c", 0, 0)
          .build();

  private static SkillPool pool(final String name) {
    return SkillPool.builder(id(name), new PointCurve(10, 0.0)).register();
  }

  private static PowerBar owned(final PoolProgress progress) {
    return PowerBars.owned(DATA, TestData.POOL, progress);
  }

  @Test
  @DisplayName("A power just learned goes on the bar, and a skill with no power does not")
  void learned() {
    final PoolProgress before = TestData.learned(PoolProgress.EMPTY, "a");
    final PoolProgress after = TestData.learned(before, "plain", "b");
    final PoolProgress saved = PowerBars.withNewPowers(DATA, TestData.POOL, before, after);
    assertEquals(Optional.of(PowerBar.EMPTY.with(1, id("a")).with(2, id("b"))), saved.bar());
    assertEquals(after.learned(), saved.learned());
  }

  @Test
  @DisplayName("Learning leaves a bar the player set as it is, but for the new power")
  void keepsTheBar() {
    final PoolProgress before =
        TestData.learned(PoolProgress.EMPTY, "a").withBar(PowerBar.EMPTY.with(4, id("a")));
    assertEquals(
        Optional.of(PowerBar.EMPTY.with(4, id("a")).with(1, id("b"))),
        PowerBars.withNewPowers(DATA, TestData.POOL, before, TestData.learned(before, "b")).bar());
    assertSame(before, PowerBars.withNewPowers(DATA, TestData.POOL, before, before));
  }

  @Test
  @DisplayName("A player who never had a bar gets their powers on it, in the order learned")
  void noBarYet() {
    assertEquals(
        PowerBar.EMPTY.with(1, id("b")).with(2, id("a")),
        owned(TestData.learned(PoolProgress.EMPTY, "b", "plain", "a")));
  }

  @Test
  @DisplayName("A power that is forgotten, unknown or of another pool is not on the bar")
  void notOwned() {
    final PowerBar bar =
        PowerBar.EMPTY
            .with(0, id("a"))
            .with(1, id("b"))
            .with(2, id("elsewhere"))
            .with(3, id("gone"));
    assertEquals(
        PowerBar.EMPTY.with(0, id("a")),
        owned(TestData.learned(PoolProgress.EMPTY, "a", "elsewhere", "gone").withBar(bar)));
  }

  @Test
  @DisplayName("A power whose file is missing is off the bar, and its slot is kept for it")
  void missingFile() {
    final PoolProgress before =
        TestData.learned(PoolProgress.EMPTY, "a", "gone")
            .withBar(PowerBar.EMPTY.with(0, id("a")).with(1, id("gone")).with(3, id("forgotten")));
    assertEquals(PowerBar.EMPTY.with(0, id("a")), owned(before));
    assertEquals(
        Optional.of(PowerBar.EMPTY.with(0, id("a")).with(1, id("gone")).with(2, id("b"))),
        PowerBars.withNewPowers(DATA, TestData.POOL, before, TestData.learned(before, "b")).bar());
  }

  @Test
  @DisplayName("A power belongs to the pool of its tree")
  void isPower() {
    assertTrue(PowerBars.isPower(DATA, TestData.POOL, id("a")));
    assertFalse(PowerBars.isPower(DATA, TestData.POOL, id("plain")));
    assertFalse(PowerBars.isPower(DATA, TestData.POOL, id("elsewhere")));
    assertFalse(PowerBars.isPower(DATA, TestData.POOL, id("gone")));
  }

  @Test
  @DisplayName("Each pool with a power in an open tree is a page, always in the same order")
  void pages() {
    assertEquals(
        List.of(FIRST, SECOND),
        PowerBars.pages(PAGES, List.of(SECOND, NO_POWERS, FIRST), tree -> true));
  }

  @Test
  @DisplayName("A pool whose tree is closed is no page")
  void closed() {
    assertEquals(
        List.of(SECOND),
        PowerBars.pages(PAGES, List.of(FIRST, SECOND), tree -> tree.pool().equals(SECOND.id())));
  }
}
