package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalDouble;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class ScrollKeysTest {

  private static final SkillLayout TALL = layout(5, 5, 5);
  private static final SkillLayout SHORT = layout(1);

  @Test
  @DisplayName("Page Up and Page Down move one view, Home and End move to the ends")
  void jumps() {
    assertEquals(
        OptionalDouble.of(-TALL.viewHeight()), ScrollKeys.jump(GLFW.GLFW_KEY_PAGE_UP, TALL));
    assertEquals(
        OptionalDouble.of(TALL.viewHeight()), ScrollKeys.jump(GLFW.GLFW_KEY_PAGE_DOWN, TALL));
    assertEquals(OptionalDouble.of(-TALL.maxScroll()), ScrollKeys.jump(GLFW.GLFW_KEY_HOME, TALL));
    assertEquals(OptionalDouble.of(TALL.maxScroll()), ScrollKeys.jump(GLFW.GLFW_KEY_END, TALL));
    assertEquals(OptionalDouble.empty(), ScrollKeys.jump(GLFW.GLFW_KEY_UP, TALL));
  }

  @Test
  @DisplayName("With nothing focused the up and down keys scroll one lane")
  void arrows() {
    assertEquals(OptionalDouble.of(-TALL.laneStep()), ScrollKeys.anywhere(GLFW.GLFW_KEY_UP, TALL));
    assertEquals(OptionalDouble.of(TALL.laneStep()), ScrollKeys.anywhere(GLFW.GLFW_KEY_DOWN, TALL));
    assertEquals(OptionalDouble.empty(), ScrollKeys.anywhere(GLFW.GLFW_KEY_LEFT, TALL));
    assertEquals(OptionalDouble.of(TALL.maxScroll()), ScrollKeys.anywhere(GLFW.GLFW_KEY_END, TALL));
  }

  @Test
  @DisplayName("A tree that fits leaves the arrow keys free to move the focus")
  void noScroll() {
    assertEquals(OptionalDouble.empty(), ScrollKeys.anywhere(GLFW.GLFW_KEY_DOWN, SHORT));
  }

  @Test
  @DisplayName("Only the four arrow keys are arrows")
  void isArrow() {
    assertTrue(ScrollKeys.isArrow(GLFW.GLFW_KEY_UP));
    assertTrue(ScrollKeys.isArrow(GLFW.GLFW_KEY_DOWN));
    assertTrue(ScrollKeys.isArrow(GLFW.GLFW_KEY_LEFT));
    assertTrue(ScrollKeys.isArrow(GLFW.GLFW_KEY_RIGHT));
    assertFalse(ScrollKeys.isArrow(GLFW.GLFW_KEY_PAGE_UP));
    assertFalse(ScrollKeys.isArrow(GLFW.GLFW_KEY_BACKSPACE));
    assertFalse(ScrollKeys.isArrow(GLFW.GLFW_KEY_DELETE));
  }

  private static SkillLayout layout(final Integer... lanes) {
    return SkillLayout.of(
        427, 240, new SkillLayout.Needs(List.of(lanes), 3, 26, 150, 80, true, true, 0));
  }
}
