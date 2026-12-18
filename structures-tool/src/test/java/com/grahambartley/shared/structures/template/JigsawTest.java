package com.grahambartley.shared.structures.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

  @ParameterizedTest(name = "facing {0}, top {1}")
  @CsvSource({
    "up_north, north",
    "north, sideways",
    "'', north",
    "up, up",
    "down, down",
    "up, down"
  })
  void facesAndTopsMustBeDirections(final String facing, final String top) {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Jigsaw(
                new Pos(0, 0, 0),
                facing,
                top,
                "md:a",
                "md:b",
                "md:p",
                "minecraft:air",
                "aligned",
                0));
  }

  @ParameterizedTest(name = "{0} is saved as {1}")
  @CsvSource({"stone_bricks, minecraft:stone_bricks", "md:seed, md:seed"})
  void aFinalStateAlwaysHasANamespace(final String finalState, final String saved) {
    final Jigsaw jigsaw =
        new Jigsaw(
            new Pos(0, 0, 0), "up", "north", "md:a", "md:b", "md:p", finalState, "aligned", 0);
    assertEquals(saved, jigsaw.finalState());
    assertEquals(saved, jigsaw.moved(new Pos(1, 0, 0), finalState).finalState());
  }

  @ParameterizedTest(name = "facing {0}")
  @CsvSource({"east, north", "west, down", "south, up"})
  void aSidewaysJigsawAlwaysHasTopUp(final String facing, final String top) {
    assertEquals(
        "up",
        new Jigsaw(new Pos(0, 0, 0), facing, top, "md:a", "md:b", "md:p", "air", "aligned", 0)
            .top());
  }
}
