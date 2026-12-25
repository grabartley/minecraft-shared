package com.grahambartley.shared.config.file;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSetting.MovedFrom;
import com.grahambartley.shared.config.spec.DeclaredSetting.Rule;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.spec.JsonPath;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

final class ConfigReader {

  private final List<DeclaredSection> sections;
  private final List<String> warnings = new ArrayList<>();
  private boolean changed;

  ConfigReader(final List<DeclaredSection> sections) {
    this.sections = sections;
  }

  SettingValues read(final JsonObject root) {
    final List<DeclaredSetting<?>> settings =
        sections.stream().flatMap(s -> s.settings().stream()).toList();
    final Map<DeclaredSetting<?>, Object> values = new HashMap<>();
    for (final DeclaredSetting<?> setting : settings) {
      values.put(setting, value(root, setting));
    }
    dropUnknown(root);
    return repaired(settings, SettingValues.defaults(settings).withRaw(values));
  }

  List<String> warnings() {
    return warnings;
  }

  boolean changed() {
    return changed;
  }

  private <T> T value(final JsonObject root, final DeclaredSetting<T> setting) {
    Optional<JsonElement> json = setting.jsonPath().get(root);
    if (json.isEmpty() && setting.movedFrom().isPresent()) {
      json = setting.movedFrom().get().path().get(root);
      if (json.isPresent()) {
        changed = true;
      }
    }
    if (json.isEmpty()) {
      changed = true;
      return setting.defaultValue();
    }
    final Optional<T> read = setting.kind().fromJson(json.get());
    if (read.isEmpty()) {
      changed = true;
      final Optional<T> unreadable = setting.kind().whenUnreadable();
      if (unreadable.isPresent()) {
        warnings.add(
            "Setting '"
                + setting.id()
                + "' was "
                + json.get()
                + ", which cannot be read, so it was brought to "
                + setting.kind().text(unreadable.get()));
        return unreadable.get();
      }
      warnings.add(
          "Setting '"
              + setting.id()
              + "' cannot be read, so it uses its default, "
              + setting.kind().text(setting.defaultValue()));
      return setting.defaultValue();
    }
    final List<String> unusable = setting.kind().unusable(json.get());
    if (!unusable.isEmpty()) {
      changed = true;
      warnings.add(
          "Dropped unusable entries of '" + setting.id() + "': " + String.join(", ", unusable));
    }
    final T normalised = setting.kind().normalise(read.get());
    if (!normalised.equals(read.get())) {
      changed = true;
      warnings.add(
          "Setting '"
              + setting.id()
              + "' was "
              + json.get()
              + ", so it was brought to "
              + setting.kind().text(normalised));
    }
    return normalised;
  }

  private SettingValues repaired(
      final List<DeclaredSetting<?>> settings, final SettingValues read) {
    final List<String> unrepaired = new ArrayList<>();
    SettingValues values = read;
    for (final DeclaredSetting<?> setting : settings) {
      for (final Rule rule : setting.rules()) {
        if (rule.repair().isEmpty()) {
          continue;
        }
        try {
          if (rule.holds().test(values)) {
            continue;
          }
          final Optional<SettingValues> repair =
              repair(settings, rule, rule.repair().get(), values);
          if (repair.isPresent()) {
            logRepair(settings, values, repair.get());
            values = repair.get();
          } else {
            unrepaired.add("'" + setting.id() + "'");
          }
        } catch (RuntimeException error) {
          unrepaired.add("'" + setting.id() + "' (" + error + ")");
        }
      }
    }
    if (!unrepaired.isEmpty()) {
      warnings.add(
          "Values that do not fit together could not be repaired, so they load as they are: "
              + String.join(", ", unrepaired));
    }
    return values;
  }

  private static Optional<SettingValues> repair(
      final List<DeclaredSetting<?>> settings,
      final Rule broken,
      final UnaryOperator<ConfigValues> repair,
      final SettingValues before) {
    final ConfigValues wanted = repair.apply(before);
    if (!settings.stream().allMatch(setting -> inRange(setting, wanted))) {
      return Optional.empty();
    }
    final Map<DeclaredSetting<?>, Object> normalised = new HashMap<>();
    settings.forEach(setting -> normalised.put(setting, normalised(setting, wanted)));
    final SettingValues after = before.withRaw(normalised);
    final boolean keepsRules =
        settings.stream()
            .flatMap(setting -> setting.rules().stream())
            .allMatch(rule -> rule.holds().test(after) || !rule.holds().test(before));
    return keepsRules && broken.holds().test(after) ? Optional.of(after) : Optional.empty();
  }

  private static <T> boolean inRange(final DeclaredSetting<T> setting, final ConfigValues values) {
    return setting.problem(values.get(setting)).isEmpty();
  }

  private static <T> T normalised(final DeclaredSetting<T> setting, final ConfigValues values) {
    return setting.kind().normalise(values.get(setting));
  }

  private void logRepair(
      final List<DeclaredSetting<?>> settings,
      final SettingValues before,
      final SettingValues after) {
    changed = true;
    for (final DeclaredSetting<?> setting : settings) {
      if (!after.raw(setting).equals(before.raw(setting))) {
        warnings.add(
            "'"
                + setting.id()
                + "' was "
                + text(setting, before)
                + ", which does not fit the settings around it, so it was brought to "
                + text(setting, after));
      }
    }
  }

  private static <T> String text(final DeclaredSetting<T> setting, final ConfigValues values) {
    return setting.kind().text(values.get(setting));
  }

  private void dropUnknown(final JsonObject root) {
    final List<JsonPath> known =
        sections.stream()
            .flatMap(section -> section.settings().stream())
            .map(DeclaredSetting::jsonPath)
            .toList();
    final List<JsonPath> moved =
        sections.stream()
            .flatMap(section -> section.settings().stream())
            .flatMap(setting -> setting.movedFrom().stream())
            .map(MovedFrom::path)
            .toList();
    for (final Map.Entry<String, JsonElement> top : root.entrySet()) {
      if (!top.getKey().equals(DeclaredSpec.SCHEMA_VERSION_KEY)) {
        dropUnknown(List.of(top.getKey()), top.getValue(), known, moved);
      }
    }
  }

  private void dropUnknown(
      final List<String> segments,
      final JsonElement value,
      final List<JsonPath> known,
      final List<JsonPath> moved) {
    final JsonPath path = new JsonPath(segments);
    if (known.contains(path)) {
      return;
    }
    if (value.isJsonObject() && known.stream().anyMatch(path::within)) {
      for (final Map.Entry<String, JsonElement> child : value.getAsJsonObject().entrySet()) {
        final List<String> deeper = new ArrayList<>(segments);
        deeper.add(child.getKey());
        dropUnknown(deeper, child.getValue(), known, moved);
      }
      return;
    }
    changed = true;
    if (!moved.contains(path) && moved.stream().noneMatch(path::within)) {
      warnings.add("Dropped unknown key '" + path + "'");
    }
  }
}
