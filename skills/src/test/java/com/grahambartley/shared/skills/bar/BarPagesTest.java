package com.grahambartley.shared.skills.bar;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.MinecraftBootstrapExtension;
import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class BarPagesTest {

  private static final SkillPool FIRST = pool("pages_a");
  private static final SkillPool SECOND = pool("pages_b");
  private static final SkillPool NO_POWERS = pool("pages_c");
  private static final SkillData DATA =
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

  @Test
  @DisplayName("Each pool with a power in an open tree is a page, always in the same order")
  void pages() {
    assertEquals(
        List.of(FIRST, SECOND), BarPages.of(DATA, List.of(SECOND, NO_POWERS, FIRST), tree -> true));
  }

  @Test
  @DisplayName("A pool whose tree is closed is no page")
  void closed() {
    assertEquals(
        List.of(SECOND),
        BarPages.of(DATA, List.of(FIRST, SECOND), tree -> tree.pool().equals(SECOND.id())));
  }
}
