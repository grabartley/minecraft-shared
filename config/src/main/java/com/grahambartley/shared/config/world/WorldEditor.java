package com.grahambartley.shared.config.world;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.network.ConfigSync;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class WorldEditor {

  private WorldEditor() {}

  public static EditOutcome edit(
      final MinecraftServer server,
      final ConfigSpec spec,
      final Map<Setting<?>, Object> edits,
      final Optional<ServerPlayerEntity> editor) {
    final Optional<StoredConfig> store = WorldConfigs.store(spec);
    if (store.isEmpty()) {
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.no_world")));
    }
    if (store.get().locked()) {
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.newer_file")));
    }
    final EditOutcome outcome =
        ConfigEdits.apply(spec.worldSettings(), store.get().values(), edits);
    if (!(outcome instanceof EditOutcome.Accepted accepted) || accepted.changed().isEmpty()) {
      return outcome;
    }
    try {
      store.get().commit(accepted.values());
    } catch (IOException error) {
      Config.LOGGER.error("Could not save {}: {}", store.get().file().path(), error.getMessage());
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.could_not_save")));
    }
    accepted.changed().forEach(setting -> setting.changed(accepted.values().raw(setting)));
    ConfigSync.sendChanged(server, spec, accepted.changed(), accepted.values());
    announce(server, spec, accepted, editor);
    return outcome;
  }

  public static Text changeMessage(
      final ConfigSpec spec, final Setting<?> setting, final ConfigValues values) {
    return Text.translatable(
        Config.key("changed"),
        Text.translatable(spec.titleKey()),
        setting.label(),
        shown(setting, values));
  }

  private static <T> Text shown(final Setting<T> setting, final ConfigValues values) {
    return setting.shown(values.get(setting));
  }

  private static void announce(
      final MinecraftServer server,
      final ConfigSpec spec,
      final EditOutcome.Accepted accepted,
      final Optional<ServerPlayerEntity> editor) {
    for (final Setting<?> setting : accepted.changed()) {
      final Text message = changeMessage(spec, setting, accepted.values());
      Config.LOGGER.info("{}", message.getString());
      final Text shown = message.copy().formatted(Formatting.GRAY, Formatting.ITALIC);
      for (final ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
        if (editor.map(player::equals).orElse(false)
            || !player.hasPermissionLevel(ConfigAccess.OPERATOR_LEVEL)) {
          continue;
        }
        player.sendMessage(shown);
      }
    }
  }
}
