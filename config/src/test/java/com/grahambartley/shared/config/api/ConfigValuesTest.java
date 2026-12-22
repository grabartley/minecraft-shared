package com.grahambartley.shared.config.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigValuesTest {

  @Test
  @DisplayName("the defaults hold every setting, and a changed copy leaves them as they were")
  void defaultsAndChanges() {
    final Setting<Integer> delay = Setting.integer("delay", 40, 1, 600);
    final Setting<Boolean> particles = Setting.bool("particles", true);
    final ConfigSpec spec =
        ConfigSpec.builder("values_test")
            .section("general", delay)
            .clientSection("visuals", particles)
            .build();

    final ConfigValues defaults = ConfigValues.defaults(spec);
    final ConfigValues changed = defaults.with(delay, 80);

    assertEquals(40, defaults.get(delay));
    assertEquals(true, defaults.get(particles));
    assertEquals(80, changed.get(delay));
  }
}
