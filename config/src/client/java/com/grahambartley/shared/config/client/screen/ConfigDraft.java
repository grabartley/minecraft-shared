package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.edit.Problem;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.text.Text;

public final class ConfigDraft {

  private final DeclaredSpec spec;
  private final Map<DeclaredSpec, SettingValues> clientBases = new LinkedHashMap<>();
  private final Map<DeclaredSetting<?>, Object> edits = new LinkedHashMap<>();
  private final Map<DeclaredSetting<?>, String> typed = new LinkedHashMap<>();
  private final Map<DeclaredSetting<?>, Text> unreadable = new LinkedHashMap<>();
  private SettingValues worldBase;
  private boolean worldEditable;

  public ConfigDraft(
      final DeclaredSpec spec,
      final List<DeclaredSpec> modules,
      final Function<DeclaredSpec, SettingValues> clientBase,
      final SettingValues worldBase,
      final boolean worldEditable) {
    this.spec = spec;
    clientBases.put(spec, clientBase.apply(spec));
    modules.forEach(module -> clientBases.put(module, clientBase.apply(module)));
    this.worldBase = worldBase;
    this.worldEditable = worldEditable;
  }

  public List<DeclaredSection> sections() {
    final List<DeclaredSection> sections = new ArrayList<>();
    clientBases.keySet().forEach(shown -> sections.addAll(shown.clientSections()));
    sections.addAll(spec.worldSections());
    return sections;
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

  <T> T saved(final DeclaredSetting<T> setting) {
    return setting.cast(base(setting).raw(setting));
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
    for (final DeclaredSection section : sections()) {
      for (final DeclaredSetting<?> setting : section.settings()) {
        if (editable(setting)) {
          set(setting, setting.defaultValue());
        }
      }
    }
  }

  public void rebase(
      final Function<DeclaredSpec, SettingValues> client, final SettingValues world) {
    clientBases.replaceAll((shown, base) -> client.apply(shown));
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

  public Map<DeclaredSetting<?>, Object> clientChanges(final DeclaredSpec shown) {
    return changes(shown.clientSettings());
  }

  public Optional<Text> saveClient(
      final BiFunction<DeclaredSpec, Map<DeclaredSetting<?>, Object>, EditOutcome> save) {
    for (final DeclaredSpec shown : clientBases.keySet()) {
      final Map<DeclaredSetting<?>, Object> changes = clientChanges(shown);
      if (!changes.isEmpty()
          && save.apply(shown, changes) instanceof EditOutcome.Rejected rejected) {
        return Optional.of(refusal(shown, rejected.reason()));
      }
    }
    return Optional.empty();
  }

  private Text refusal(final DeclaredSpec shown, final Text reason) {
    return shown == spec
        ? reason
        : Text.translatable(
            Config.key("reason.setting"), Text.translatable(shown.titleKey()), reason);
  }

  public Map<DeclaredSetting<?>, Object> worldChanges() {
    return changes(spec.worldSettings());
  }

  public List<Problem> problems() {
    final List<Problem> problems = new ArrayList<>();
    unreadable.forEach((setting, reason) -> problems.add(new Problem(setting, reason)));
    clientBases.forEach(
        (shown, base) ->
            problems.addAll(
                ConfigEdits.problems(shown.clientSettings(), base, clientChanges(shown))));
    if (worldEditable) {
      problems.addAll(ConfigEdits.problems(spec.worldSettings(), worldBase, worldChanges()));
    }
    return problems;
  }

  Optional<Problem> problem(final DeclaredSetting<?> setting) {
    return problems().stream().filter(problem -> problem.setting() == setting).findFirst();
  }

  private Map<DeclaredSetting<?>, Object> changes(final List<DeclaredSetting<?>> scope) {
    final Map<DeclaredSetting<?>, Object> changes = new LinkedHashMap<>();
    edits.forEach(
        (setting, value) -> {
          if (scope.contains(setting)) {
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
    if (!setting.client()) {
      return worldBase;
    }
    return clientBases.entrySet().stream()
        .filter(shown -> shown.getKey().clientSettings().contains(setting))
        .findFirst()
        .orElseThrow()
        .getValue();
  }
}
