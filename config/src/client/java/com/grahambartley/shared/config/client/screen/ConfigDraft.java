package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.Problem;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.text.Text;

public final class ConfigDraft {

  private final DeclaredSpec spec;
  private final Map<DeclaredSetting<?>, Object> edits = new LinkedHashMap<>();
  private final Map<DeclaredSetting<?>, String> typed = new LinkedHashMap<>();
  private final Map<DeclaredSetting<?>, Text> unreadable = new LinkedHashMap<>();
  private SettingValues clientBase;
  private SettingValues worldBase;
  private boolean worldEditable;

  public ConfigDraft(
      final DeclaredSpec spec,
      final SettingValues clientBase,
      final SettingValues worldBase,
      final boolean worldEditable) {
    this.spec = spec;
    this.clientBase = clientBase;
    this.worldBase = worldBase;
    this.worldEditable = worldEditable;
  }

  public boolean editable(final DeclaredSetting<?> setting) {
    return !setting.isHidden() && (setting.client() || worldEditable);
  }

  public void worldEditable(final boolean editable) {
    this.worldEditable = editable;
    if (!editable) {
      spec.worldSettings().forEach(this::forget);
    }
  }

  public Object value(final DeclaredSetting<?> setting) {
    return edits.containsKey(setting) ? edits.get(setting) : base(setting).raw(setting);
  }

  public <T> T get(final DeclaredSetting<T> setting) {
    return setting.cast(value(setting));
  }

  public Optional<String> typed(final DeclaredSetting<?> setting) {
    return Optional.ofNullable(typed.get(setting));
  }

  public void set(final DeclaredSetting<?> setting, final Object value) {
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

  public <T> void type(final DeclaredSetting<T> setting, final String text) {
    if (!editable(setting)) {
      return;
    }
    final Optional<T> parsed = setting.kind().parse(text);
    if (parsed.isPresent()) {
      set(setting, parsed.get());
    } else {
      edits.remove(setting);
      unreadable.put(setting, setting.kind().unreadable(text, setting.unit()));
    }
    typed.put(setting, text);
  }

  public void reset() {
    for (final DeclaredSetting<?> setting : spec.settings()) {
      if (editable(setting)) {
        set(setting, setting.defaultValue());
      }
    }
  }

  public void rebase(final SettingValues client, final SettingValues world) {
    this.clientBase = client;
    this.worldBase = world;
    for (final DeclaredSetting<?> setting : List.copyOf(edits.keySet())) {
      if (edits.get(setting).equals(base(setting).raw(setting))) {
        edits.remove(setting);
      }
    }
  }

  boolean edited(final DeclaredSetting<?> setting) {
    return edits.containsKey(setting) || unreadable.containsKey(setting);
  }

  public Map<DeclaredSetting<?>, Object> clientChanges() {
    return changes(true);
  }

  public Map<DeclaredSetting<?>, Object> worldChanges() {
    return changes(false);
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

  Optional<Problem> problem(final DeclaredSetting<?> setting) {
    return problems().stream().filter(problem -> problem.setting() == setting).findFirst();
  }

  private Map<DeclaredSetting<?>, Object> changes(final boolean client) {
    final Map<DeclaredSetting<?>, Object> changes = new LinkedHashMap<>();
    edits.forEach(
        (setting, value) -> {
          if (setting.client() == client) {
            changes.put(setting, value);
          }
        });
    return changes;
  }

  private void forget(final DeclaredSetting<?> setting) {
    edits.remove(setting);
    typed.remove(setting);
    unreadable.remove(setting);
  }

  private SettingValues base(final DeclaredSetting<?> setting) {
    return setting.client() ? clientBase : worldBase;
  }
}
