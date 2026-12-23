package com.grahambartley.shared.skills.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.client.api.SkillTab;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OpenTabsTest {

  private static final SkillTab ONE = ScreenData.TAB;
  private static final SkillTab TWO = ScreenData.OTHER_TAB;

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

  private static Optional<Text> no(final String why) {
    return Optional.of(Text.literal(why));
  }
}
