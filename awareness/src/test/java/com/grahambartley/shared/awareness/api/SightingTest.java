package com.grahambartley.shared.awareness.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

class SightingTest {

  @Test
  void offCentreIsTheSizeOfTheYawOffEitherWay() {
    assertEquals(35.0, new Sighting(Vec3d.ZERO, 4.0, -35.0).offCentre());
    assertEquals(35.0, new Sighting(Vec3d.ZERO, 4.0, 35.0).offCentre());
  }
}
