package com.grahambartley.shared.skills.client.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.SkillPool;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarHudTest {

  private static final Identifier POWER = Identifier.of("test", "power");
  private static final SkillPool POOL =
      SkillPool.builder(Identifier.of("test", "shown_bar"), new PointCurve(10, 0.0)).register();

  private static int slots(final PowerBar bar) {
    return new PowerBarHud.ShownBar(POOL, 1, 1, bar).slots();
  }

  @Test
  @DisplayName("an empty bar draws no slots")
  void empty() {
    assertEquals(0, slots(PowerBar.EMPTY));
  }

  @Test
  @DisplayName("the bar is drawn up to its last power, with the empty slots before it")
  void upToTheLast() {
    assertEquals(3, slots(PowerBar.EMPTY.with(2, POWER)));
  }
}
