package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.TestSpecs;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigLangCheckTest {

  @Test
  @DisplayName("every section, setting and option needs a title or label and a description")
  void required() {
    final List<String> keys = ConfigLangCheck.requiredKeys(new TestSpecs().spec);
    assertTrue(keys.contains("config.test_mod.title"));
    assertTrue(keys.contains("config.test_mod.general.title"));
    assertTrue(keys.contains("config.test_mod.general.description"));
    assertTrue(keys.contains("config.test_mod.general.delay"));
    assertTrue(keys.contains("config.test_mod.general.delay.description"));
    assertTrue(keys.contains("config.test_mod.general.mode.owner_only"));
    assertTrue(keys.contains("config.test_mod.general.mode.everyone"));
    assertEquals(1 + 3 * 2 + 11 * 2 + 2, keys.size());
  }

  @Test
  @DisplayName("missing keys are listed and present ones are not")
  void missing() {
    final TestSpecs specs = new TestSpecs();
    final List<String> present = new ArrayList<>(ConfigLangCheck.requiredKeys(specs.spec));
    present.remove("config.test_mod.general.delay.description");
    assertEquals(
        List.of("config.test_mod.general.delay.description"),
        ConfigLangCheck.missing(specs.spec, present));
  }
}
