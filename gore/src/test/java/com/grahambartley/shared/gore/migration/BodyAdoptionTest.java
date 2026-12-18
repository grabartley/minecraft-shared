package com.grahambartley.shared.gore.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.body.TestBodies;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BodyAdoptionTest {

  private static final BodyState OLD = TestBodies.lost("RIGHT_ARM");
  private static final BodyState CURRENT = TestBodies.lost("LEFT_LEG");

  @Test
  @DisplayName("an old body moves in when the module holds none for the entity")
  void movesOld() {
    assertEquals(OLD, BodyAdoption.kept(null, OLD));
  }

  @Test
  @DisplayName("a body the module already holds wins over an old one")
  void keepsCurrent() {
    assertEquals(CURRENT, BodyAdoption.kept(CURRENT, OLD));
  }
}
