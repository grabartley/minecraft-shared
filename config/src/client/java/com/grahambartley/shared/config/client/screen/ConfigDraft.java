package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.Problem;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.text.Text;

public final class ConfigDraft {

  private final ConfigSpec spec;
  private final Map<Setting<?>, Object> edits = new LinkedHashMap<>();
  private final Map<Setting<?>, String> typed = new LinkedHashMap<>();
  private final Map<Setting<?>, Text> unreadable = new LinkedHashMap<>();
  private ConfigValues clientBase;
  private ConfigValues worldBase;
  private boolean worldEditable;

  public ConfigDraft(
      final ConfigSpec spec,
      final ConfigValues clientBase,
      final ConfigValues worldBase,
      final boolean worldEditable) {
    this.spec = spec;
    this.clientBase = clientBase;
    this.worldBase = worldBase;
    this.worldEditable = worldEditable;
  }

  public ConfigSpec spec() {
    return spec;
  }

  public boolean editable(final Setting<?> setting) {
    return !setting.isHidden() && (setting.client() || worldEditable);
  }

  public void worldEditable(final boolean editable) {
    this.worldEditable = editable;
    if (!editable) {
      spec.worldSettings().forEach(this::forget);
    }
  }

  public Object value(final Setting<?> setting) {
    return edits.containsKey(setting) ? edits.get(setting) : base(setting).raw(setting);
  }

  public <T> T get(final Setting<T> setting) {
    return setting.cast(value(setting));
  }

  public Optional<String> typed(final Setting<?> setting) {
    return Optional.ofNullable(typed.get(setting));
  }

  public void set(final Setting<?> setting, final Object value) {
    if (!editable(setting)) {
      return;
    }
    typed.remove(setting);
    unreadable.remove(setting);
    if (value.equals(base(setting).raw(setting))) {
      edits.remove(setting);
    } else {
      edits.put(setting, value);
    }
  }

  public <T> void type(final Setting<T> setting, final String text) {
    if (!editable(setting)) {
      return;
    }
    final Optional<T> parsed = setting.kind().parse(text);
    if (parsed.isPresent()) {
      set(setting, parsed.get());
    } else {
      edits.remove(setting);
      unreadable.put(setting, Text.translatable(Config.key("reason.not_a_number")));
    }
    typed.put(setting, text);
  }

  public void reset() {
    for (final Setting<?> setting : spec.settings()) {
      if (editable(setting)) {
        set(setting, setting.defaultValue());
      }
    }
  }

  public void rebase(final ConfigValues client, final ConfigValues world) {
    this.clientBase = client;
    this.worldBase = world;
    for (final Setting<?> setting : List.copyOf(edits.keySet())) {
      if (edits.get(setting).equals(base(setting).raw(setting))) {
        edits.remove(setting);
      }
    }
  }

  public boolean edited(final Setting<?> setting) {
    return edits.containsKey(setting) || unreadable.containsKey(setting);
  }

  public Map<Setting<?>, Object> clientChanges() {
    return changes(true);
  }

  public Map<Setting<?>, Object> worldChanges() {
    return changes(false);
  }

  public boolean changed() {
    return !edits.isEmpty();
  }

  public List<Problem> problems() {
    final List<Problem> problems = new ArrayList<>();
    unreadable.forEach((setting, reason) -> problems.add(new Problem(setting, reason)));
    problems.addAll(ConfigEdits.problems(spec.clientSettings(), clientBase, clientChanges()));
    if (worldEditable) {
      problems.addAll(ConfigEdits.problems(spec.worldSettings(), worldBase, worldChanges()));
    }
    return problems;
  }

  public Optional<Problem> problem(final Setting<?> setting) {
    return problems().stream().filter(problem -> problem.setting() == setting).findFirst();
  }

  private Map<Setting<?>, Object> changes(final boolean client) {
    final Map<Setting<?>, Object> changes = new LinkedHashMap<>();
    edits.forEach(
        (setting, value) -> {
          if (setting.client() == client) {
            changes.put(setting, value);
          }
        });
    return changes;
  }

  private void forget(final Setting<?> setting) {
    edits.remove(setting);
    typed.remove(setting);
    unreadable.remove(setting);
  }

  private ConfigValues base(final Setting<?> setting) {
    return setting.client() ? clientBase : worldBase;
  }
}
