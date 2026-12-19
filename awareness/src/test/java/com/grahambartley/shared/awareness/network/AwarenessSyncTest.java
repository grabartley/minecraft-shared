package com.grahambartley.shared.awareness.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AwarenessSyncTest {

  @ParameterizedTest
  @CsvSource({"0, true", "1, false", "2, true", "3, false", "1000, true"})
  void sendsAtMostOnceEveryTwoTicks(final long tick, final boolean due) {
    assertEquals(due, AwarenessSync.due(tick));
  }
}
