package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.command.ServerConfigCommands;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.world.WorldConfigs;
import com.grahambartley.shared.config.world.WorldEditor;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class WorldSettings {

  private WorldSettings() {}

  public static <T> T value(final Setting<T> setting) {
    requireWorld(setting);
    return WorldConfigs.values(ConfigRegistry.require(setting)).get(setting);
  }

  public static ConfigValues values(final ConfigSpec spec) {
    return WorldConfigs.values(Declared.spec(spec));
  }

  public static int showStatus(final ServerCommandSource source, final ConfigSpec spec) {
    return ServerConfigCommands.showStatus(source, Declared.spec(spec));
  }

  public static <T> Optional<Text> set(
      final MinecraftServer server, final Setting<T> setting, final T value) {
    return edit(server, setting, value, Optional.empty());
  }

  public static <T> Optional<Text> set(
      final ServerCommandSource source, final Setting<T> setting, final T value) {
    return edit(source.getServer(), setting, value, Optional.ofNullable(source.getPlayer()));
  }

  private static <T> Optional<Text> edit(
      final MinecraftServer server,
      final Setting<T> setting,
      final T value,
      final Optional<ServerPlayerEntity> editor) {
    requireWorld(setting);
    final EditOutcome outcome =
        WorldEditor.edit(
            server,
            ConfigRegistry.require(setting),
            Map.of(Declared.setting(setting), value),
            editor);
    return outcome instanceof EditOutcome.Rejected rejected
        ? Optional.of(rejected.reason())
        : Optional.empty();
  }

  public static <T> void onChange(
      final Setting<T> setting, final BiConsumer<MinecraftServer, T> listener) {
    requireWorld(setting);
    Declared.setting(setting).onWorldChange(listener);
  }

  private static void requireWorld(final Setting<?> setting) {
    final DeclaredSetting<?> declared = Declared.setting(setting);
    if (declared.section() != null && declared.client()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' is a client setting and has no world value");
    }
    ConfigRegistry.require(setting);
  }
}
