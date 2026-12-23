package com.grahambartley.shared.skills.client.screen;

import java.util.Optional;
import org.lwjgl.glfw.GLFW;

enum KeyAction {
  CHOOSE_TAB,
  LEARN,
  PICK_UP,
  PUT_DOWN,
  CLEAR;

  static Optional<KeyAction> of(
      final Target target, final int key, final boolean placeable, final boolean carrying) {
    final boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
    if (enter || key == GLFW.GLFW_KEY_SPACE) {
      return Optional.of(
          switch (target) {
            case final Target.OfTab tab -> CHOOSE_TAB;
            case final Target.OfSkill skill -> enter && placeable ? PICK_UP : LEARN;
            case final Target.OfSlot slot -> carrying ? PUT_DOWN : PICK_UP;
          });
    }
    final boolean delete = key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE;
    return delete && target instanceof Target.OfSlot ? Optional.of(CLEAR) : Optional.empty();
  }
}
