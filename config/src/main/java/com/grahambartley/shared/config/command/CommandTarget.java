package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public interface CommandTarget<S> {

  DeclaredSpec spec();

  String root();

  default Optional<String> group() {
    return Optional.empty();
  }

  default CommandLayout layout() {
    return CommandLayout.SECTIONS;
  }

  default String path() {
    return "/" + root() + group().map(name -> " " + name).orElse("");
  }

  List<DeclaredSection> sections();

  SettingValues values(S source);

  EditOutcome edit(S source, Map<DeclaredSetting<?>, Object> edits);

  boolean canEdit(S source);

  void feedback(S source, Text message);

  void error(S source, Text message);

  default List<String> names(final DeclaredSetting<?> setting) {
    return List.of();
  }

  Stream<Identifier> registryIds(S source, RegistryKey<? extends Registry<?>> registry);

  default List<DeclaredSetting<?>> settings() {
    return sections().stream().flatMap(section -> section.settings().stream()).toList();
  }
}
