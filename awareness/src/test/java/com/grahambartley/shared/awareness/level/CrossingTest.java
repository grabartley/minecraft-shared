package com.grahambartley.shared.awareness.level;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CrossingTest {

  static Stream<Arguments> changes() {
    return Stream.of(
        Arguments.of(0.0, 0.0, EnumSet.noneOf(Crossing.class)),
        Arguments.of(0.0, 0.1, EnumSet.of(Crossing.NOTICED)),
        Arguments.of(0.0, 50.0, EnumSet.of(Crossing.NOTICED, Crossing.HALF_WAY)),
        Arguments.of(49.9, 50.0, EnumSet.of(Crossing.HALF_WAY)),
        Arguments.of(50.0, 60.0, EnumSet.noneOf(Crossing.class)),
        Arguments.of(99.9, 100.0, EnumSet.of(Crossing.ALERTED)),
        Arguments.of(10.0, 100.0, EnumSet.of(Crossing.HALF_WAY, Crossing.ALERTED)),
        Arguments.of(100.0, 100.0, EnumSet.noneOf(Crossing.class)),
        Arguments.of(80.0, 20.0, EnumSet.noneOf(Crossing.class)),
        Arguments.of(20.0, 0.0, EnumSet.noneOf(Crossing.class)));
  }

  @ParameterizedTest
  @MethodSource("changes")
  void reportsOnlyUpwardCrossings(
      final double before, final double after, final Set<Crossing> expected) {
    assertEquals(expected, Crossing.between(before, after));
  }
}
