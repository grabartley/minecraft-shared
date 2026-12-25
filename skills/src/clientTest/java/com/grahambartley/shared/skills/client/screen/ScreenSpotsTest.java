package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.client.api.SkillTab;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ScreenSpotsTest {

  private static final List<SkillTab> TABS = List.of(ScreenData.TAB, ScreenData.OTHER_TAB);
  private static final SkillData TALL =
      TestData.oneBranch().skill("top", 0, 0).skill("bottom", 0, 12).build();

  @Test
  @DisplayName("Every part is found under its own middle")
  void findsParts() {
    final ScreenSpots spots = spots(TABS, true, 0);
    for (final Target target : spots.inOrder()) {
      if (!target.equals(new Target.OfSkill(id("bottom")))) {
        assertEquals(Optional.of(target), under(spots, target));
      }
    }
  }

  @Test
  @DisplayName("A skill scrolled out of view cannot be pointed at, and scrolled in it can")
  void hiddenSkill() {
    final Target bottom = new Target.OfSkill(id("bottom"));
    assertTrue(under(spots(TABS, true, 0), bottom).filter(bottom::equals).isEmpty());
    assertFalse(spots(TABS, true, 0).isShown(bottom));
    final int end = layout(true).maxScroll();
    assertEquals(Optional.of(bottom), under(spots(TABS, true, end), bottom));
    assertTrue(spots(TABS, true, end).isShown(bottom));
    assertFalse(spots(TABS, true, end).isShown(new Target.OfSkill(id("top"))));
    assertTrue(spots(TABS, true, end).isShown(new Target.OfSlot(0)));
  }

  @Test
  @DisplayName("The keyboard goes through tabs, then skills, then slots")
  void order() {
    assertEquals(
        List.of(
            new Target.OfTab(ScreenData.TAB),
            new Target.OfTab(ScreenData.OTHER_TAB),
            new Target.OfSkill(id("top")),
            new Target.OfSkill(id("bottom")),
            new Target.OfSlot(0),
            new Target.OfSlot(1),
            new Target.OfSlot(2),
            new Target.OfSlot(3),
            new Target.OfSlot(4)),
        spots(TABS, true, 0).inOrder());
  }

  @Test
  @DisplayName("One tab has no tab row and a pool without powers has no slots")
  void absentParts() {
    final ScreenSpots spots = spots(List.of(ScreenData.TAB), false, 0);
    assertEquals(
        List.of(new Target.OfSkill(id("top")), new Target.OfSkill(id("bottom"))), spots.inOrder());
    assertEquals(Optional.empty(), spots.box(new Target.OfTab(ScreenData.TAB)));
    assertEquals(Optional.empty(), spots.box(new Target.OfSlot(0)));
    final PowerBarRow bar = PowerBarRow.in(layout(false));
    assertEquals(OptionalInt.empty(), spots.slotAt(bar.left(), bar.top()));
  }

  private static Optional<Target> under(final ScreenSpots spots, final Target target) {
    final ScreenSpots.Box box = spots.box(target).orElseThrow();
    return spots.at(box.x() + box.width() / 2.0, box.y() + box.height() / 2.0);
  }

  private static ScreenSpots spots(final List<SkillTab> tabs, final boolean bar, final int scroll) {
    final SkillLayout layout = layout(bar);
    return new ScreenSpots(
        tabs,
        layout,
        TabRow.of(
            layout.left(), layout.top(), layout.width(), tabs.stream().map(tab -> 30).toList()),
        bar,
        SkillSpot.of(view(bar), layout, scroll));
  }

  private static SkillLayout layout(final boolean bar) {
    return ScreenData.layout(view(bar), 427, 240);
  }

  private static TabView view(final boolean bar) {
    return ScreenData.view(
        ScreenData.TAB, TALL, bar ? Optional.of(PowerBar.EMPTY) : Optional.empty());
  }
}
