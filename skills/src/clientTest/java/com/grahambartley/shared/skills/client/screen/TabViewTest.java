package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestData;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class TabViewTest {

  private static final SkillData DATA = TestData.oneBranch().skill("dash", 0, 0).build();
  private static final PowerBar BAR = PowerBar.EMPTY.with(0, id("dash")).with(1, id("removed"));

  @Test
  @DisplayName("A slot shows its power, unless the data no longer has it or there is no bar")
  void slots() {
    final TabView view = ScreenData.view(ScreenData.TAB, DATA, Optional.of(BAR));
    assertEquals(Optional.of(id("dash")), view.powerOn(0));
    assertEquals(DATA.skill(id("dash")), view.onSlot(0));
    assertEquals(Optional.empty(), view.powerOn(1));
    assertEquals(Optional.empty(), view.powerOn(2));
    assertEquals(
        Optional.empty(), ScreenData.view(ScreenData.TAB, DATA, Optional.empty()).powerOn(0));
  }

  @Test
  @DisplayName("Moved powers keep the shape, and new data, another tab or losing the bar change it")
  void shape() {
    final TabView view = ScreenData.view(ScreenData.TAB, DATA, Optional.of(BAR));
    assertTrue(view.hasShapeOf(ScreenData.view(ScreenData.TAB, DATA, Optional.of(PowerBar.EMPTY))));
    assertFalse(view.hasShapeOf(ScreenData.view(ScreenData.TAB, DATA, Optional.empty())));
    assertFalse(view.hasShapeOf(ScreenData.view(ScreenData.OTHER_TAB, DATA, Optional.of(BAR))));
    final SkillData reloaded = TestData.oneBranch().skill("dash", 1, 0).build();
    assertFalse(view.hasShapeOf(ScreenData.view(ScreenData.TAB, reloaded, Optional.of(BAR))));
  }
}
