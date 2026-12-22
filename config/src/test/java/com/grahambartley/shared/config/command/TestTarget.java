package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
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

  private final DeclaredSpec spec;
  private SettingValues values;
  final CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();

  TestTarget(final DeclaredSpec spec) {
    this.spec = spec;
    this.values = SettingValues.defaults(spec.worldSettings());
    new ConfigCommandTree<>(this).register(dispatcher, spec.commandAliases());
  }

  int run(final Source source, final String command) throws CommandSyntaxException {
    return dispatcher.execute(command, source);
  }

  SettingValues current() {
    return values;
  }

  @Override
  public DeclaredSpec spec() {
    return spec;
  }

  @Override
  public String root() {
    return spec.commandRoot();
  }

  @Override
  public List<DeclaredSection> sections() {
    return spec.worldSections();
  }

  @Override
  public SettingValues values(final Source source) {
    return values;
  }

  @Override
  public EditOutcome edit(final Source source, final Map<DeclaredSetting<?>, Object> edits) {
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
