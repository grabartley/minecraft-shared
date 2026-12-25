package com.grahambartley.shared.skills.client.screen;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.lwjgl.glfw.GLFW;

@ExtendWith(MinecraftBootstrapExtension.class)
class KeyActionTest {

  private static final Target TAB = new Target.OfTab(ScreenData.TAB);
  private static final Target SKILL = new Target.OfSkill(id("skill"));
  private static final Target SLOT = new Target.OfSlot(2);

  @Test
  @DisplayName("Enter picks up a power the player owns, and Space learns its next rank")
  void ownedPower() {
    assertEquals(
        Optional.of(KeyAction.PICK_UP),
        KeyAction.of(SKILL, GLFW.GLFW_KEY_ENTER, true, false, true));
    assertEquals(
        Optional.of(KeyAction.PICK_UP),
        KeyAction.of(SKILL, GLFW.GLFW_KEY_KP_ENTER, true, false, true));
    assertEquals(
        Optional.of(KeyAction.LEARN), KeyAction.of(SKILL, GLFW.GLFW_KEY_SPACE, true, false, true));
  }

  @Test
  @DisplayName("Enter and Space learn any other skill")
  void otherSkill() {
    assertEquals(
        Optional.of(KeyAction.LEARN), KeyAction.of(SKILL, GLFW.GLFW_KEY_ENTER, false, false, true));
    assertEquals(
        Optional.of(KeyAction.LEARN), KeyAction.of(SKILL, GLFW.GLFW_KEY_SPACE, false, false, true));
  }

  @Test
  @DisplayName("A skill scrolled out of view is brought back before a key can act on it")
  void hiddenSkill() {
    for (final int key : new int[] {GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE}) {
      assertEquals(Optional.of(KeyAction.REVEAL), KeyAction.of(SKILL, key, true, false, false));
      assertEquals(Optional.of(KeyAction.REVEAL), KeyAction.of(SKILL, key, false, false, false));
    }
  }

  @Test
  @DisplayName("Every key that can act is one the screen checks when it opens")
  void keys() {
    for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) {
      assertEquals(
          KeyAction.KEYS.contains(key), KeyAction.of(SLOT, key, false, false, true).isPresent());
    }
  }

  @Test
  @DisplayName("Enter on a slot puts down the power that is moved, or picks up its own")
  void slot() {
    assertEquals(
        Optional.of(KeyAction.PUT_DOWN),
        KeyAction.of(SLOT, GLFW.GLFW_KEY_ENTER, false, true, true));
    assertEquals(
        Optional.of(KeyAction.PICK_UP),
        KeyAction.of(SLOT, GLFW.GLFW_KEY_ENTER, false, false, true));
  }

  @Test
  @DisplayName("Delete and Backspace clear a slot and do nothing elsewhere")
  void clear() {
    for (final int key : new int[] {GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE}) {
      assertEquals(Optional.of(KeyAction.CLEAR), KeyAction.of(SLOT, key, false, false, true));
      assertEquals(Optional.empty(), KeyAction.of(SKILL, key, true, false, true));
      assertEquals(Optional.empty(), KeyAction.of(TAB, key, false, false, true));
    }
  }

  @Test
  @DisplayName("Enter opens a tab, and any other key does nothing")
  void others() {
    assertEquals(
        Optional.of(KeyAction.CHOOSE_TAB),
        KeyAction.of(TAB, GLFW.GLFW_KEY_ENTER, false, false, true));
    assertEquals(Optional.empty(), KeyAction.of(SKILL, GLFW.GLFW_KEY_A, true, false, true));
  }
}
