package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.ConfigSection;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public interface CommandTarget<S> {

  ConfigSpec spec();

  String root();

  List<ConfigSection> sections();

  ConfigValues values(S source);

  EditOutcome edit(S source, Map<Setting<?>, Object> edits);

  boolean canEdit(S source);

  void feedback(S source, Text message);

  void error(S source, Text message);

  Stream<Identifier> registryIds(S source, RegistryKey<? extends Registry<?>> registry);

  default List<Setting<?>> settings() {
    return sections().stream().flatMap(section -> section.settings().stream()).toList();
  }
}
