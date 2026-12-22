package com.grahambartley.shared.animation.client.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.loading.math.MathParser;

class ClipVariablesTest {

  @Test
  @DisplayName("a clip reads the value a variable has for the player at that moment")
  void readsNow() {
    ClipVariables.define("variable.test_spread", (player, tickDelta) -> 10.0 * tickDelta);
    ClipVariables.readFor(null, 0.5F);
    assertEquals(5.0, MathParser.getVariableFor("variable.test_spread").get());
    ClipVariables.readFor(null, 0.75F);
    assertEquals(7.5, MathParser.getVariableFor("variable.test_spread").get());
  }

  @Test
  @DisplayName("a name a clip could not use as a variable is refused")
  void refusesOtherNames() {
    assertThrows(
        IllegalArgumentException.class, () -> ClipVariables.define("spread", (player, at) -> 0.0));
  }
}
