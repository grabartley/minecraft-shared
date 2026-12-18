package com.grahambartley.shared.config.access;

import com.grahambartley.shared.config.Config;
import com.mojang.authlib.GameProfile;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ConfigAccess {

  public static final int OPERATOR_LEVEL = 2;

  private ConfigAccess() {}

  public static boolean canEdit(
      final boolean operator, final Optional<GameProfile> host, final GameProfile player) {
    return operator
        || host.map(owner -> owner.getName().equalsIgnoreCase(player.getName())).orElse(false);
  }

  public static boolean canEdit(final ServerPlayerEntity player) {
    final MinecraftServer server = player.getServer();
    return canEdit(
        player.hasPermissionLevel(OPERATOR_LEVEL),
        Optional.ofNullable(server).map(MinecraftServer::getHostProfile),
        player.getGameProfile());
  }

  public static boolean canRunCommands(final ServerCommandSource source) {
    return source.hasPermissionLevel(OPERATOR_LEVEL);
  }

  public static Text readOnlyReason() {
    return Text.translatable(Config.key("reason.read_only"));
  }
}
