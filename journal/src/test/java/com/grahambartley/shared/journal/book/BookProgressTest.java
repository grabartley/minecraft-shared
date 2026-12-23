package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.advancement.AdvancementFrame;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BookProgressTest {

  @ParameterizedTest(name = "hidden {0}, {1} of {2} steps: {3}")
  @CsvSource({
    "false, TASK, 1, true",
    "false, TASK, 5, true",
    "false, GOAL, 5, true",
    "false, CHALLENGE, 1, true",
    "false, CHALLENGE, 2, false",
    "true, TASK, 1, false",
    "true, CHALLENGE, 1, false"
  })
  @DisplayName("hidden advancements and challenges of many steps are left out of the share")
  void counted(
      final boolean hidden, final AdvancementFrame frame, final int steps, final boolean expected) {
    assertEquals(expected, BookProgress.counted(hidden, frame, steps));
  }
}
