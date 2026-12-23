package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class SelectionTest {

  private static final Target TAB = new Target.OfTab(ScreenData.TAB);
  private static final Target OTHER_TAB = new Target.OfTab(ScreenData.OTHER_TAB);
  private static final Target FIRST = new Target.OfSkill(id("first"));
  private static final Target SECOND = new Target.OfSkill(id("second"));
  private static final Target SLOT = new Target.OfSlot(1);
  private static final List<Target> ALL = List.of(TAB, OTHER_TAB, FIRST, SECOND, SLOT);
  private static final List<Target> ONE_TAB = List.of(FIRST, SECOND, SLOT);

  private final Selection selection = new Selection();

  @Test
  @DisplayName("With the keyboard the open tab starts selected, or the first skill without tabs")
  void start() {
    selection.useKeys();
    assertEquals(Optional.of(OTHER_TAB), selection.start(ALL, ScreenData.OTHER_TAB));
    assertEquals(Optional.of(FIRST), selection.start(ONE_TAB, ScreenData.TAB));
    assertEquals(Optional.empty(), selection.start(List.of(), ScreenData.TAB));
  }

  @Test
  @DisplayName("With the mouse nothing is selected, not even what the keyboard had")
  void mouse() {
    selection.useKeys();
    selection.useMouse();
    selection.keep(Optional.of(SECOND));
    assertEquals(Optional.empty(), selection.start(ALL, ScreenData.TAB));
  }

  @Test
  @DisplayName("A rebuild keeps what was selected while it is still there")
  void rebuild() {
    selection.useKeys();
    selection.keep(Optional.of(SECOND));
    assertEquals(Optional.of(SECOND), selection.start(ALL, ScreenData.TAB));
    selection.keep(Optional.of(OTHER_TAB));
    assertEquals(Optional.of(OTHER_TAB), selection.start(ALL, ScreenData.TAB));
    selection.keep(Optional.of(SECOND));
    assertEquals(Optional.of(TAB), selection.start(List.of(TAB, FIRST), ScreenData.TAB));
  }

  @Test
  @DisplayName("What was kept counts for one rebuild only")
  void keptOnce() {
    selection.useKeys();
    selection.keep(Optional.of(SECOND));
    selection.start(ALL, ScreenData.TAB);
    assertEquals(Optional.of(TAB), selection.start(ALL, ScreenData.TAB));
  }

  @Test
  @DisplayName("Changing tab moves the selection from the old tab to the new one and keeps a slot")
  void changeTab() {
    selection.useKeys();
    selection.keepAcrossTabs(Optional.of(TAB));
    assertEquals(Optional.of(OTHER_TAB), selection.start(ALL, ScreenData.OTHER_TAB));
    selection.keepAcrossTabs(Optional.of(SLOT));
    assertEquals(Optional.of(SLOT), selection.start(ALL, ScreenData.OTHER_TAB));
  }

  @Test
  @DisplayName("A held key counts once until it is released")
  void heldKey() {
    assertTrue(selection.press(GLFW.GLFW_KEY_SPACE));
    assertFalse(selection.press(GLFW.GLFW_KEY_SPACE));
    selection.release(GLFW.GLFW_KEY_SPACE);
    assertTrue(selection.press(GLFW.GLFW_KEY_SPACE));
  }

  @Test
  @DisplayName("A key already down when the screen opens does nothing until it is released")
  void heldOnOpening() {
    selection.open(false, List.of(GLFW.GLFW_KEY_ENTER));
    assertFalse(selection.byMouse());
    assertFalse(selection.press(GLFW.GLFW_KEY_ENTER));
    assertTrue(selection.press(GLFW.GLFW_KEY_SPACE));
    selection.release(GLFW.GLFW_KEY_ENTER);
    assertTrue(selection.press(GLFW.GLFW_KEY_ENTER));
  }

  @Test
  @DisplayName("Opening again forgets keys from the last time")
  void openAgain() {
    selection.press(GLFW.GLFW_KEY_ENTER);
    selection.open(true, List.of());
    assertTrue(selection.byMouse());
    assertTrue(selection.press(GLFW.GLFW_KEY_ENTER));
  }
}
