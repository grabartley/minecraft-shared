package com.grahambartley.shared.skills.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerCuesTest {

  @Test
  @DisplayName("a cue is found by its id, and an id is taken only once")
  void registers() {
    final Identifier id = Identifier.of("power_cues_test", "cue");
    final PowerCue cue = (skill, ticks) -> {};
    assertEquals(Optional.empty(), PowerCues.find(id));
    PowerCues.register(id, cue);
    assertEquals(Optional.of(cue), PowerCues.find(id));
    assertThrows(IllegalStateException.class, () -> PowerCues.register(id, cue));
  }
}
