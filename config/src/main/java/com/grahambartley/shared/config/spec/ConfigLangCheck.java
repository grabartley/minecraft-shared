package com.grahambartley.shared.config.spec;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ConfigLangCheck {

  private ConfigLangCheck() {}

  public static List<String> requiredKeys(final DeclaredSpec spec) {
    final Set<String> keys = new LinkedHashSet<>();
    keys.add(spec.titleKey());
    for (final DeclaredSection section : spec.sections()) {
      keys.add(section.titleKey());
      keys.add(section.descriptionKey());
      for (final DeclaredSetting<?> setting : section.settings()) {
        keys.add(setting.langStem());
        keys.add(setting.descriptionKey());
        if (setting.kind() instanceof ChoiceKind<?> choice) {
          choice.values().forEach(value -> keys.add(ChoiceKind.langKey(setting.langStem(), value)));
        }
      }
    }
    return List.copyOf(keys);
  }

  public static List<String> missing(final DeclaredSpec spec, final Collection<String> present) {
    final Set<String> known = Set.copyOf(present);
    final List<String> missing = new ArrayList<>();
    for (final String key : requiredKeys(spec)) {
      if (!known.contains(key)) {
        missing.add(key);
      }
    }
    return missing;
  }
}
