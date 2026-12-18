package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JigsawTest {

  @Test
  void movedTakesANewPositionAndFinalState() {
    final Jigsaw jigsaw =
        new Jigsaw(
            new Pos(0, 0, 0),
            "up",
            "north",
            "md:a",
            "md:b",
            "md:pool",
            "minecraft:air",
            "aligned",
            0);
    assertEquals(
        new Jigsaw(
            new Pos(1, 2, 1),
            "up",
            "north",
            "md:a",
            "md:b",
            "md:pool",
            "minecraft:stone",
            "aligned",
            0),
        jigsaw.moved(new Pos(1, 2, 1), "minecraft:stone"));
  }

  @ParameterizedTest(name = "facing {0} with top {1} is {2}")
  @CsvSource({
    "up, north, up_north",
    "down, north, down_north",
    "down, east, down_east",
    "east, north, east_up",
    "south, west, south_up"
  })
  void anUpOrDownJigsawTurnsByItsTopAndASidewaysOnePointsUp(
      final String facing, final String top, final String orientation) {
    assertEquals(
        orientation,
        new Jigsaw(new Pos(0, 0, 0), facing, top, "a", "b", "p", "f", "aligned", 0).orientation());
  }
}
