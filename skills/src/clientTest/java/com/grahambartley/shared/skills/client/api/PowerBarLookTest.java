package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillPool;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerBarLookTest {

  @Test
  @DisplayName("a pool has the default look until its mod gives it one, once")
  void registers() {
    final SkillPool pool =
        SkillPool.builder(Identifier.of("power_bar_look_test", "pool"), new PointCurve(10, 0.0))
            .register();
    final PowerBarLook look = PowerBarLook.builder().keyColour(0x123456).build();
    assertSame(PowerBarLook.DEFAULT, PowerBarLook.of(pool));
    PowerBarLook.register(pool, look);
    assertSame(look, PowerBarLook.of(pool));
    assertEquals(PowerBarLook.DEFAULT.slot(), look.slot());
    assertThrows(IllegalStateException.class, () -> PowerBarLook.register(pool, look));
  }
}
