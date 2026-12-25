package com.grahambartley.shared.config.client.command;

import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.client.ClientConfigs;
import com.grahambartley.shared.config.client.RuntimeNames;
import com.grahambartley.shared.config.command.CommandTarget;
import com.grahambartley.shared.config.command.ConfigCommandTree;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.DeclaredSection;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.spec.IdentifierListKind;
import com.grahambartley.shared.config.value.SettingValues;
import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record ClientConfigCommands(DeclaredSpec spec)
    implements CommandTarget<FabricClientCommandSource> {

  public static void register(
      final CommandDispatcher<FabricClientCommandSource> dispatcher, final DeclaredSpec spec) {
    if (spec.clientSections().isEmpty()) {
      return;
    }
    new ConfigCommandTree<>(new ClientConfigCommands(spec)).register(dispatcher, List.of());
  }

  @Override
  public String root() {
    return spec.clientCommandRoot();
  }

  @Override
  public Optional<String> group() {
    return spec.clientCommandGroup();
  }

  @Override
  public CommandLayout layout() {
    return spec.clientCommandLayout();
  }

  @Override
  public List<String> names(final DeclaredSetting<?> setting) {
    return RuntimeNames.of(setting);
  }

  @Override
  public List<DeclaredSection> sections() {
    return spec.clientSections();
  }

  @Override
  public SettingValues values(final FabricClientCommandSource source) {
    return ClientConfigs.values(spec);
  }

  @Override
  public EditOutcome edit(
      final FabricClientCommandSource source, final Map<DeclaredSetting<?>, Object> edits) {
    return ClientConfigs.edit(spec, edits);
  }

  @Override
  public boolean canEdit(final FabricClientCommandSource source) {
    return true;
  }

  @Override
  public void feedback(final FabricClientCommandSource source, final Text message) {
    source.sendFeedback(message);
  }

  @Override
  public void error(final FabricClientCommandSource source, final Text message) {
    source.sendError(message);
  }

  @Override
  public Stream<Identifier> registryIds(
      final FabricClientCommandSource source, final RegistryKey<? extends Registry<?>> registry) {
    return source.getRegistryManager().getOptional(registry).stream()
        .flatMap(IdentifierListKind::choices);
  }
}
