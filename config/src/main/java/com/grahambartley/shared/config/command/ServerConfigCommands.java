package com.grahambartley.shared.config.command;

import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.value.SettingValues;
import com.grahambartley.shared.config.world.WorldConfigs;
import com.grahambartley.shared.config.world.WorldEditor;
import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record ServerConfigCommands(DeclaredSpec spec)
    implements CommandTarget<ServerCommandSource> {

  public static void register(
      final CommandDispatcher<ServerCommandSource> dispatcher, final DeclaredSpec spec) {
    if (spec.worldSections().isEmpty()) {
      return;
    }
    new ConfigCommandTree<>(new ServerConfigCommands(spec))
        .register(dispatcher, spec.commandAliases());
  }

  public static int showStatus(final ServerCommandSource source, final DeclaredSpec spec) {
    return new ConfigCommandTree<>(new ServerConfigCommands(spec)).showStatus(source);
  }

  @Override
  public String root() {
    return spec.commandRoot();
  }

  @Override
  public Optional<String> group() {
    return spec.commandGroup();
  }

  @Override
  public CommandLayout layout() {
    return spec.commandLayout();
  }

  @Override
  public List<DeclaredSection> sections() {
    return spec.worldSections();
  }

  @Override
  public SettingValues values(final ServerCommandSource source) {
    return WorldConfigs.values(spec);
  }

  @Override
  public EditOutcome edit(
      final ServerCommandSource source, final Map<DeclaredSetting<?>, Object> edits) {
    if (!canEdit(source)) {
      return new EditOutcome.Rejected(ConfigAccess.readOnlyReason());
    }
    return WorldEditor.edit(
        source.getServer(), spec, edits, Optional.ofNullable(source.getPlayer()));
  }

  @Override
  public boolean canEdit(final ServerCommandSource source) {
    return ConfigAccess.canRunCommands(source);
  }

  @Override
  public void feedback(final ServerCommandSource source, final Text message) {
    source.sendFeedback(() -> message, false);
  }

  @Override
  public void error(final ServerCommandSource source, final Text message) {
    source.sendError(message);
  }

  @Override
  public Stream<Identifier> registryIds(
      final ServerCommandSource source, final RegistryKey<? extends Registry<?>> registry) {
    return source.getRegistryManager().getOptional(registry).stream()
        .flatMap(IdentifierListKind::choices);
  }
}
