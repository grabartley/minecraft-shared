package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SkillConditionsTest {

  @BeforeAll
  static void register() {
    SkillConditions.register(id("conditions/yes"), player -> true);
    SkillConditions.register(id("conditions/no"), player -> false);
  }

  @DisplayName("A tree is open to all, or as its condition says, and closed when nobody made it")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{pool:'test:pool'}; true",
        "{pool:'test:pool',condition:'test:conditions/yes'}; true",
        "{pool:'test:pool',condition:'test:conditions/no'}; false",
        "{pool:'test:pool',condition:'test:conditions/unknown'}; false",
      })
  void openTrees(final String line) {
    final String[] parts = line.split("; ");
    assertEquals(Boolean.parseBoolean(parts[1]), parse(SkillTree.CODEC, parts[0]).isOpenTo(null));
  }

  @Test
  @DisplayName("An id can be registered once")
  void twice() {
    assertThrows(
        IllegalStateException.class,
        () -> SkillConditions.register(id("conditions/yes"), player -> false));
    assertFalse(SkillConditions.isRegistered(id("conditions/unknown")));
  }
}
