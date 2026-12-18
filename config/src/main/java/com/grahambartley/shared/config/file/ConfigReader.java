package com.grahambartley.shared.config.file;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.grahambartley.shared.config.spec.ConfigSection;
import com.grahambartley.shared.config.spec.MovedFrom;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class ConfigReader {

  private final List<ConfigSection> sections;
  private final List<String> warnings = new ArrayList<>();
  private boolean changed;

  ConfigReader(final List<ConfigSection> sections) {
    this.sections = sections;
  }

  ConfigValues read(final JsonObject root) {
    final List<Setting<?>> settings =
        sections.stream().flatMap(s -> s.settings().stream()).toList();
    final Map<Setting<?>, Object> values = new HashMap<>();
    for (final Setting<?> setting : settings) {
      values.put(setting, value(root, setting));
    }
    dropUnknown(root);
    return ConfigValues.defaults(settings).withRaw(values);
  }

  List<String> warnings() {
    return warnings;
  }

  boolean changed() {
    return changed;
  }

  private <T> T value(final JsonObject root, final Setting<T> setting) {
    Optional<JsonElement> json = entry(root, setting.section().jsonKey(), setting.jsonKey());
    if (json.isEmpty() && setting.movedFrom().isPresent()) {
      final MovedFrom moved = setting.movedFrom().get();
      json = entry(root, moved.section(), moved.key());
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
      warnings.add("Setting '" + setting.id() + "' has the wrong type, so it uses its default");
      return setting.defaultValue();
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

  private static Optional<JsonElement> entry(
      final JsonObject root, final String section, final String key) {
    final JsonElement holder = root.get(section);
    if (holder == null || !holder.isJsonObject()) {
      return Optional.empty();
    }
    return Optional.ofNullable(holder.getAsJsonObject().get(key));
  }

  private void dropUnknown(final JsonObject root) {
    final Map<String, Set<String>> known = new HashMap<>();
    for (final ConfigSection section : sections) {
      final Set<String> keys = known.computeIfAbsent(section.jsonKey(), unused -> new HashSet<>());
      section.settings().forEach(setting -> keys.add(setting.jsonKey()));
    }
    final Set<String> moved = new HashSet<>();
    sections.stream()
        .flatMap(section -> section.settings().stream())
        .flatMap(setting -> setting.movedFrom().stream())
        .forEach(from -> moved.add(from.section() + "." + from.key()));
    for (final Map.Entry<String, JsonElement> top : root.entrySet()) {
      if (top.getKey().equals(ConfigFile.SCHEMA_VERSION)) {
        continue;
      }
      final Set<String> keys = known.get(top.getKey());
      if (keys == null || !top.getValue().isJsonObject()) {
        unknown(top.getKey(), moved);
        continue;
      }
      for (final String key : top.getValue().getAsJsonObject().keySet()) {
        if (!keys.contains(key)) {
          unknown(top.getKey() + "." + key, moved);
        }
      }
    }
  }

  private void unknown(final String path, final Set<String> moved) {
    changed = true;
    if (moved.contains(path) || moved.stream().anyMatch(old -> old.startsWith(path + "."))) {
      return;
    }
    warnings.add("Dropped unknown key '" + path + "'");
  }
}
