package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunClipTest {

  @Test
  @DisplayName("every clip has its own name in data")
  void names() {
    assertEquals(
        GunClip.values().length,
        Arrays.stream(GunClip.values()).map(GunClip::asString).collect(Collectors.toSet()).size());
  }

  @Test
  @DisplayName("an aimed shot is stood in for by the shot from the hip")
  void standIn() {
    assertEquals(Optional.of(GunClip.HIP_FIRE), GunClip.AIMED_FIRE.standIn());
    assertEquals(Optional.empty(), GunClip.HIP_FIRE.standIn());
  }
}
