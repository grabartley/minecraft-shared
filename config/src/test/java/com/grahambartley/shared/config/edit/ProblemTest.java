package com.grahambartley.shared.config.edit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestLanguage;
import com.grahambartley.shared.config.TestSpecs;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProblemTest {

  @BeforeAll
  static void language() {
    TestLanguage.install();
  }

  @Test
  @DisplayName("a problem names its setting before the reason")
  void message() {
    final TestSpecs specs = new TestSpecs();
    assertEquals(
        "config.test_mod.general.delay: Too slow",
        new Problem(specs.delay, Text.literal("Too slow")).message().getString());
  }
}
