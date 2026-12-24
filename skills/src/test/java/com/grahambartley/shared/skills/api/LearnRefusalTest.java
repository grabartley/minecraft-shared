package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.TestLanguages;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class LearnRefusalTest {

  @Test
  @DisplayName("A mod's own reason has a key in the mod's namespace")
  void ownReason() {
    assertEquals(
        "skill_refusal.test.needs_stage", new LearnRefusal(id("needs_stage")).translationKey());
  }

  @DisplayName("Every reason of the module has a text in every language")
  @ParameterizedTest
  @MethodSource("com.grahambartley.shared.skills.TestLanguages#all")
  void texts(final String language) {
    final Map<String, String> keys = TestLanguages.load(language);
    assertEquals(TestLanguages.load("en_us").keySet(), keys.keySet());
    Stream.of(
            LearnRefusal.SWITCHED_OFF,
            LearnRefusal.UNKNOWN_SKILL,
            LearnRefusal.TREE_CLOSED,
            LearnRefusal.ALREADY_LEARNED,
            LearnRefusal.NEEDS_RANK_BEFORE,
            LearnRefusal.NEEDS_SKILL,
            LearnRefusal.TOO_FEW_POINTS)
        .forEach(
            refusal ->
                assertTrue(keys.containsKey(refusal.translationKey()), refusal.translationKey()));
  }
}
