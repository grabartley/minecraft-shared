package com.grahambartley.shared.config.edit;

import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.spec.SettingRule;
import com.grahambartley.shared.config.value.ConfigValues;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.text.Text;

public final class ConfigEdits {

  private ConfigEdits() {}

  public static EditOutcome apply(
      final List<Setting<?>> scope, final ConfigValues base, final Map<Setting<?>, Object> edits) {
    final List<Problem> problems = problems(scope, base, edits);
    if (!problems.isEmpty()) {
      return new EditOutcome.Rejected(problems.getFirst().message());
    }
    final ConfigValues next = base.withRaw(normalised(edits));
    final List<Setting<?>> changed =
        scope.stream().filter(setting -> !next.raw(setting).equals(base.raw(setting))).toList();
    return new EditOutcome.Accepted(next, changed);
  }

  public static List<Problem> problems(
      final List<Setting<?>> scope, final ConfigValues base, final Map<Setting<?>, Object> edits) {
    final List<Problem> problems = new ArrayList<>();
    for (final Map.Entry<Setting<?>, Object> edit : edits.entrySet()) {
      if (!scope.contains(edit.getKey())) {
        throw new IllegalArgumentException(
            "Setting '" + edit.getKey().id() + "' is not in this scope");
      }
      problem(edit.getKey(), edit.getValue())
          .ifPresent(reason -> problems.add(new Problem(edit.getKey(), reason)));
    }
    if (!problems.isEmpty()) {
      return problems;
    }
    final ConfigValues candidate = base.withRaw(normalised(edits));
    for (final Setting<?> setting : scope) {
      for (final SettingRule rule : setting.rules()) {
        final boolean breaks = !rule.holds().test(candidate);
        final boolean newlyBroken = edits.containsKey(setting) || rule.holds().test(base);
        if (breaks && newlyBroken) {
          problems.add(new Problem(setting, Text.translatable(rule.reasonKey())));
        }
      }
    }
    return problems;
  }

  private static <T> Optional<Text> problem(final Setting<T> setting, final Object value) {
    return setting.problem(setting.cast(value));
  }

  private static Map<Setting<?>, Object> normalised(final Map<Setting<?>, Object> edits) {
    final Map<Setting<?>, Object> result = new LinkedHashMap<>();
    edits.forEach((setting, value) -> result.put(setting, normalise(setting, value)));
    return result;
  }

  private static <T> T normalise(final Setting<T> setting, final Object value) {
    return setting.kind().normalise(setting.cast(value));
  }
}
