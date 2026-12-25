package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.ScreenRect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ScreenPlanTest {

  @Test
  @DisplayName("For the arrow keys the slots lie below every skill, even one scrolled out of view")
  void slotsBelowSkills() {
    final TabView view =
        ScreenData.view(
            ScreenData.TAB,
            TestData.oneBranch().skill("top", 0, 0).skill("bottom", 0, 12).build(),
            Optional.of(PowerBar.EMPTY));
    final SkillLayout layout = ScreenData.layout(view, 427, 240);
    final ScreenSpots spots =
        new ScreenSpots(
            List.of(ScreenData.TAB),
            layout,
            new TabRow(0, List.of(), List.of()),
            true,
            SkillSpot.of(view, layout, 0));
    final ScreenRect skill = place(new Target.OfSkill(id("bottom")), spots, layout);
    final ScreenRect slot = place(new Target.OfSlot(0), spots, layout);
    assertTrue(skill.getBottom() > layout.powerBarY());
    assertTrue(slot.getTop() > skill.getBottom());
    assertEquals(PowerBarRow.in(layout).slotX(0), slot.getLeft());
  }

  private static ScreenRect place(
      final Target target, final ScreenSpots spots, final SkillLayout layout) {
    return ScreenPlan.place(target, spots.box(target).orElseThrow(), layout);
  }
}
