package com.grahambartley.shared.skills.client.screen;

import java.util.List;
import java.util.Optional;
import org.lwjgl.glfw.GLFW;

enum KeyAction {
  CHOOSE_TAB,
  REVEAL,
  LEARN,
  PICK_UP,
  PUT_DOWN,
  CLEAR;

  static final List<Integer> KEYS =
      List.of(
          GLFW.GLFW_KEY_ENTER,
          GLFW.GLFW_KEY_KP_ENTER,
          GLFW.GLFW_KEY_SPACE,
          GLFW.GLFW_KEY_DELETE,
          GLFW.GLFW_KEY_BACKSPACE);

  static Optional<KeyAction> of(
      final Target target,
      final int key,
      final boolean placeable,
      final boolean carrying,
      final boolean shown) {
    final boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
    if (enter || key == GLFW.GLFW_KEY_SPACE) {
      return Optional.of(
          switch (target) {
            case final Target.OfTab tab -> CHOOSE_TAB;
            case final Target.OfSkill skill when !shown -> REVEAL;
            case final Target.OfSkill skill -> enter && placeable ? PICK_UP : LEARN;
            case final Target.OfSlot slot -> carrying ? PUT_DOWN : PICK_UP;
          });
    }
    final boolean delete = key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE;
    return delete && target instanceof Target.OfSlot ? Optional.of(CLEAR) : Optional.empty();
  }
}
