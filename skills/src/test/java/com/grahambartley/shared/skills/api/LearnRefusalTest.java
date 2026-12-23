package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.skills.SkillsModule;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.util.Language;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LearnRefusalTest {

  private static Map<String, String> lang(final String language) throws IOException {
    final Map<String, String> keys = new HashMap<>();
    final String path = "/assets/" + SkillsModule.MOD_ID + "/lang/" + language + ".json";
    try (InputStream stream = LearnRefusalTest.class.getResourceAsStream(path)) {
      Language.load(stream, keys::put);
    }
    return keys;
  }

  @Test
  @DisplayName("A mod's own reason has a key in the mod's namespace")
  void ownReason() {
    assertEquals(
        "skill_refusal.test.needs_stage", new LearnRefusal(id("needs_stage")).translationKey());
  }

  @DisplayName("Every reason of the module has a text in every language")
  @ParameterizedTest
  @ValueSource(strings = {"en_us", "de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  void texts(final String language) throws IOException {
    final Map<String, String> keys = lang(language);
    assertEquals(lang("en_us").keySet(), keys.keySet());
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
