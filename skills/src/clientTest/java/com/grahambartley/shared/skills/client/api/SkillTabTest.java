package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SkillTabTest {

  private static final Text NAME = Text.literal("Crew");

  @Test
  @DisplayName("A tab with only a name and an icon has a plain look and never refuses")
  void defaults() {
    final SkillTab tab = builder("plain").register();
    assertEquals(NAME, tab.title());
    assertSame(SkillTheme.DEFAULT, tab.theme());
    assertEquals(Optional.empty(), tab.refusal(null));
    assertEquals(SkillBranchLook.PLAIN, tab.branchLook(null, Identifier.of("test:branch")));
    assertSame(SkillRankText.FROM_DATA, tab.rankText());
    assertEquals(List.of(), tab.notes().lines(null, null, null));
    assertEquals(0, tab.footerLines());
    assertEquals(List.of(), tab.footer(null));
  }

  @Test
  @DisplayName("A footer never shows more lines than its tab made room for")
  void footer() {
    final SkillTab tab = builder("footer").footer(1, player -> List.of(NAME, NAME)).register();
    assertEquals(List.of(NAME), tab.footer(null));
    final SkillTab.Builder builder = builder("no_footer");
    assertThrows(IllegalArgumentException.class, () -> builder.footer(0, player -> List.of()));
  }

  @Test
  @DisplayName("Tabs stand in the order of their pools' ids, whichever mod loaded first")
  void order() {
    final SkillTab last = builder("order_b").register();
    final SkillTab first = builder("order_a").register();
    assertEquals(
        List.of(first, last),
        SkillTab.all().stream().filter(tab -> tab == first || tab == last).toList());
  }

  @Test
  @DisplayName("A pool has one tab")
  void once() {
    final SkillTab.Builder builder = builder("once");
    builder.register();
    assertThrows(IllegalStateException.class, builder::register);
  }

  private static SkillTab.Builder builder(final String pool) {
    return SkillTab.builder(
        SkillPool.builder(Identifier.of("skill_tab_test", pool), new PointCurve(10, 0.0))
            .register(),
        NAME,
        Identifier.of("test:icon"));
  }
}
