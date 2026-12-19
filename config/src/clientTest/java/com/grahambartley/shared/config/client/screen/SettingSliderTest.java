package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SettingSliderTest {

  @Test
  @DisplayName("the track position snaps to the nearest whole step")
  void steps() {
    assertEquals(0, SettingSlider.stepOf(0.0, 20));
    assertEquals(20, SettingSlider.stepOf(1.0, 20));
    assertEquals(7, SettingSlider.stepOf(0.34, 20));
    assertEquals(20, SettingSlider.stepOf(1.5, 20));
    assertEquals(0, SettingSlider.stepOf(-1.0, 20));
    assertEquals(0, SettingSlider.stepOf(0.7, 0));
  }
}
