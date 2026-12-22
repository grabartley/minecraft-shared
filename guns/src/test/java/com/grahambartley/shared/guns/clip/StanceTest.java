package com.grahambartley.shared.guns.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.data.GunClip;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StanceTest {

  @ParameterizedTest(name = "sprinting {0}, aimed {1}, walking {2}, steady {3}, empty {4}: {5}")
  @CsvSource({
    "false, false, false, false, false, HIP_IDLE",
    "false, true, false, false, false, AIMED_IDLE",
    "false, false, true, false, false, HIP_WALK",
    "false, true, true, false, false, AIMED_WALK",
    "false, false, false, false, true, EMPTY_HIP_IDLE",
    "false, true, false, false, true, EMPTY_AIMED_IDLE",
    "false, true, true, true, true, STEADY",
    "false, false, false, true, false, HIP_IDLE",
    "true, true, true, true, true, SPRINT"
  })
  @DisplayName("how the gun is held picks its pose")
  void pose(
      final boolean sprinting,
      final boolean aimed,
      final boolean walking,
      final boolean steady,
      final boolean empty,
      final GunClip clip) {
    assertEquals(clip, new Stance(sprinting, aimed, walking, steady, empty).pose());
  }
}
