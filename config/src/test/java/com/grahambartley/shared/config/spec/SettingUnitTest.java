package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SettingUnitTest {

  @Test
  @DisplayName("each unit has a module lang key and only percent attaches to the number")
  void units() {
    assertEquals("grahambartley_config.unit.ticks", SettingUnit.TICKS.langKey());
    assertTrue(SettingUnit.PERCENT.attached());
    assertFalse(SettingUnit.BLOCKS.attached());
  }
}
