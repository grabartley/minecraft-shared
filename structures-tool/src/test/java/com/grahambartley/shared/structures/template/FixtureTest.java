package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class FixtureTest {

  @Test
  void atHasOnlyAKindAPositionAndItsBlock() {
    assertEquals(
        new Fixture("lamp", new Pos(1, 2, 3), "vault_lamp", null, null, 0, 0),
        Fixture.at("lamp", new Pos(1, 2, 3), "vault_lamp"));
  }

  @Test
  void movedKeepsEverythingButThePosition() {
    final Fixture seed =
        new Fixture("door_seed", new Pos(0, 0, 0), "sealed_door_seed", "east", "iron", 3, 4);
    assertEquals(
        new Fixture("door_seed", new Pos(1, 1, 1), "sealed_door_seed", "east", "iron", 3, 4),
        seed.moved(new Pos(1, 1, 1)));
  }

  @ParameterizedTest(name = "block \"{0}\"")
  @NullAndEmptySource
  @ValueSource(strings = {" "})
  void needsTheBlockItMustKeep(final String block) {
    assertThrows(IllegalArgumentException.class, () -> Fixture.at("lamp", new Pos(0, 0, 0), block));
  }
}
