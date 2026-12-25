package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.impl.BindingConditions;
import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

class OpenTabsTest {

  private static final SkillTab ONE = ScreenData.TAB;
  private static final SkillTab TWO = ScreenData.OTHER_TAB;

  private final OpenTabs.ScreenKey key = new OpenTabs.ScreenKey();

  @Test
  @DisplayName("Tabs that refuse are left out and the rest open without a message")
  void someRefuse() {
    final OpenTabs open =
        OpenTabs.of(List.of(ONE, TWO), tab -> tab == ONE ? no("one") : Optional.empty());
    assertEquals(List.of(TWO), open.tabs());
    assertEquals(Optional.empty(), open.refusal());
  }

  @Test
  @DisplayName("When every tab refuses, the first one's message shows and nothing opens")
  void allRefuse() {
    final OpenTabs open =
        OpenTabs.of(List.of(ONE, TWO), tab -> no(tab == ONE ? "first" : "second"));
    assertEquals(Optional.of(Text.literal("first")), open.refusal());
    assertEquals(Optional.empty(), open.current());
  }

  @Test
  @DisplayName("With no tabs at all nothing opens and there is nothing to say")
  void none() {
    assertEquals(
        new OpenTabs(List.of(), Optional.empty()), OpenTabs.of(List.of(), tab -> no("unused")));
  }

  @Test
  @DisplayName("The screen opens on the tab last used, and on the first when that one is gone")
  void lastUsed() {
    OpenTabs.use(TWO);
    assertEquals(
        Optional.of(TWO), OpenTabs.of(List.of(ONE, TWO), tab -> Optional.empty()).current());
    assertEquals(Optional.of(ONE), OpenTabs.of(List.of(ONE), tab -> Optional.empty()).current());
  }

  @Test
  @DisplayName("Forgetting the tab last used goes back to the first one")
  void forgotten() {
    OpenTabs.use(TWO);
    OpenTabs.forget();
    assertEquals(
        Optional.of(ONE), OpenTabs.of(List.of(ONE, TWO), tab -> Optional.empty()).current());
  }

  @Test
  @DisplayName("The screen key keeps its place in the world and works on the skill screen too")
  void screenKey() {
    final KeyBinding key =
        new KeyBinding(
            "key.gb_skills.open_tabs_test",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.gb_skills.test");
    BindingConditions.declare(key, Set.of(Conditions.inWorld()));
    OpenTabs.worksOnTheScreen(key);
    assertEquals(
        List.of(Set.of(Conditions.inWorld()), Set.of(Conditions.screen(SkillScreen.class))),
        BindingConditions.of(key));
  }

  private static Optional<Text> no(final String why) {
    return Optional.of(Text.literal(why));
  }

  @Test
  @DisplayName("a press takes effect")
  void press() {
    key.press();
    assertTrue(key.takesEffect());
  }

  @Test
  @DisplayName("the repeats of a held key do nothing more")
  void repeats() {
    key.press();
    assertTrue(key.takesEffect());
    key.repeat();
    assertFalse(key.takesEffect());
    key.repeat();
    assertFalse(key.takesEffect());
  }

  @Test
  @DisplayName("a second press takes effect even when repeats of the first came with it")
  void secondPress() {
    key.repeat();
    key.press();
    assertTrue(key.takesEffect());
  }

  @Test
  @DisplayName("a press that did not come from the keyboard takes effect, also after a held key")
  void notFromTheKeyboard() {
    assertTrue(key.takesEffect());
    key.repeat();
    assertFalse(key.takesEffect());
    assertTrue(key.takesEffect());
  }
}
