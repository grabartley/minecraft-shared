package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.PowerBar;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarHudTest {

  private static final Identifier POWER = Identifier.of("test", "power");

  @Test
  @DisplayName("an empty bar draws no slots")
  void empty() {
    assertEquals(0, PowerBarHud.shownSlots(PowerBar.EMPTY));
  }

  @Test
  @DisplayName("the bar is drawn up to its last power, with the empty slots before it")
  void upToTheLast() {
    assertEquals(3, PowerBarHud.shownSlots(PowerBar.EMPTY.with(2, POWER)));
  }
}
