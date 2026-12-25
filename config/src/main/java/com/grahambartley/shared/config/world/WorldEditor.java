package com.grahambartley.shared.config.world;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.network.ConfigSync;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.text.EnglishFallback;
import com.grahambartley.shared.config.value.SettingValues;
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
      final DeclaredSpec spec,
      final Map<DeclaredSetting<?>, Object> edits,
      final Optional<ServerPlayerEntity> editor) {
    final Optional<StoredConfig> store = WorldConfigs.store(spec);
    if (store.isEmpty()) {
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.no_world")));
    }
    final EditOutcome outcome =
        store.get().edit(spec.worldSettings(), edits, "reason.could_not_save");
    if (!(outcome instanceof EditOutcome.Accepted accepted) || accepted.changed().isEmpty()) {
      return outcome;
    }
    ConfigSync.sendChanged(server, spec, accepted.changed(), accepted.values());
    announce(server, spec, accepted, editor);
    accepted.changed().forEach(setting -> setting.changed(server, accepted.values().raw(setting)));
    return outcome;
  }

  private static Text changeMessage(
      final DeclaredSpec spec, final DeclaredSetting<?> setting, final SettingValues values) {
    return Text.translatable(
        Config.key("changed"),
        Text.translatable(spec.titleKey()),
        setting.label(),
        shown(setting, values));
  }

  private static <T> Text shown(final DeclaredSetting<T> setting, final SettingValues values) {
    return setting.shown(values.get(setting));
  }

  private static void announce(
      final MinecraftServer server,
      final DeclaredSpec spec,
      final EditOutcome.Accepted accepted,
      final Optional<ServerPlayerEntity> editor) {
    for (final DeclaredSetting<?> setting : accepted.changed()) {
      final Text message = changeMessage(spec, setting, accepted.values());
      Config.LOGGER.info("{}", message.getString());
      final Text shown =
          EnglishFallback.on(message).copy().formatted(Formatting.GRAY, Formatting.ITALIC);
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
