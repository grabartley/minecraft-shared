package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.ConfigSection;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class TestTarget implements CommandTarget<TestTarget.Source> {

  record Source(boolean operator, List<String> feedback, List<String> errors) {

    static Source of(final boolean operator) {
      return new Source(operator, new ArrayList<>(), new ArrayList<>());
    }
  }

  private final ConfigSpec spec;
  private ConfigValues values;
  final CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();

  TestTarget(final ConfigSpec spec) {
    this.spec = spec;
    this.values = ConfigValues.defaults(spec.worldSettings());
    new ConfigCommandTree<>(this).register(dispatcher, spec.commandAliases());
  }

  int run(final Source source, final String command) throws CommandSyntaxException {
    return dispatcher.execute(command, source);
  }

  ConfigValues current() {
    return values;
  }

  @Override
  public ConfigSpec spec() {
    return spec;
  }

  @Override
  public String root() {
    return spec.commandRoot();
  }

  @Override
  public List<ConfigSection> sections() {
    return spec.worldSections();
  }

  @Override
  public ConfigValues values(final Source source) {
    return values;
  }

  @Override
  public EditOutcome edit(final Source source, final Map<Setting<?>, Object> edits) {
    final EditOutcome outcome = ConfigEdits.apply(spec.worldSettings(), values, edits);
    if (outcome instanceof EditOutcome.Accepted accepted) {
      values = accepted.values();
    }
    return outcome;
  }

  @Override
  public boolean canEdit(final Source source) {
    return source.operator();
  }

  @Override
  public void feedback(final Source source, final Text message) {
    source.feedback().add(message.getString());
  }

  @Override
  public void error(final Source source, final Text message) {
    source.errors().add(message.getString());
  }

  @Override
  public Stream<Identifier> registryIds(
      final Source source, final RegistryKey<? extends Registry<?>> registry) {
    return Stream.of(Identifier.ofVanilla("torch"), Identifier.ofVanilla("stone"));
  }
}
