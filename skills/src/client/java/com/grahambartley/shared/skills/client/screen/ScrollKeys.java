package com.grahambartley.shared.skills.client.screen;

import java.util.OptionalDouble;
import org.lwjgl.glfw.GLFW;

final class ScrollKeys {

  private ScrollKeys() {}

  static OptionalDouble jump(final int key, final SkillLayout layout) {
    return switch (key) {
      case GLFW.GLFW_KEY_PAGE_UP -> OptionalDouble.of(-layout.viewHeight());
      case GLFW.GLFW_KEY_PAGE_DOWN -> OptionalDouble.of(layout.viewHeight());
      case GLFW.GLFW_KEY_HOME -> OptionalDouble.of(-layout.maxScroll());
      case GLFW.GLFW_KEY_END -> OptionalDouble.of(layout.maxScroll());
      default -> OptionalDouble.empty();
    };
  }

  static OptionalDouble anywhere(final int key, final SkillLayout layout) {
    final OptionalDouble jump = jump(key, layout);
    return jump.isPresent() ? jump : step(key, layout);
  }

  static boolean isArrow(final int key) {
    return key >= GLFW.GLFW_KEY_RIGHT && key <= GLFW.GLFW_KEY_UP;
  }

  private static OptionalDouble step(final int key, final SkillLayout layout) {
    if (!layout.scrolls()) {
      return OptionalDouble.empty();
    }
    return switch (key) {
      case GLFW.GLFW_KEY_UP -> OptionalDouble.of(-layout.laneStep());
      case GLFW.GLFW_KEY_DOWN -> OptionalDouble.of(layout.laneStep());
      default -> OptionalDouble.empty();
    };
  }
}
