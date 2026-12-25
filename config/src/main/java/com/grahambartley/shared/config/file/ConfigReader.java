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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
      warnings.add(
          "DeclaredSetting '" + setting.id() + "' has the wrong type, so it uses its default");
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
          "DeclaredSetting '"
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
    SettingValues values = read;
    for (final DeclaredSetting<?> setting : settings) {
      for (final Rule rule : setting.rules()) {
        if (rule.repair().isPresent() && !rule.holds().test(values)) {
          final ConfigValues repair = rule.repair().get().apply(values);
          if (usable(settings, rule, values, repair)) {
            values = changedTo(settings, values, repair);
          } else {
            warnings.add(
                "The values of '"
                    + setting.id()
                    + "' and the settings it depends on do not fit together and could not be"
                    + " repaired, so they load as they are");
          }
        }
      }
    }
    return values;
  }

  private static boolean usable(
      final List<DeclaredSetting<?>> settings,
      final Rule repaired,
      final ConfigValues before,
      final ConfigValues after) {
    return repaired.holds().test(after)
        && settings.stream().allMatch(setting -> inRange(setting, after))
        && settings.stream()
            .flatMap(setting -> setting.rules().stream())
            .allMatch(rule -> rule.holds().test(after) || !rule.holds().test(before));
  }

  private static <T> boolean inRange(final DeclaredSetting<T> setting, final ConfigValues values) {
    return setting.problem(values.get(setting)).isEmpty();
  }

  private SettingValues changedTo(
      final List<DeclaredSetting<?>> settings,
      final SettingValues before,
      final ConfigValues after) {
    final Map<DeclaredSetting<?>, Object> changes = new LinkedHashMap<>();
    for (final DeclaredSetting<?> setting : settings) {
      if (!after.get(setting).equals(before.get(setting))) {
        changes.put(setting, normalised(setting, after));
        warnings.add(
            "'"
                + setting.id()
                + "' was "
                + text(setting, before)
                + ", which does not fit the settings around it, so it was brought to "
                + text(setting, after));
      }
    }
    changed = true;
    return before.withRaw(changes);
  }

  private static <T> T normalised(final DeclaredSetting<T> setting, final ConfigValues values) {
    return setting.kind().normalise(values.get(setting));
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
