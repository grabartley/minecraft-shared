package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.client.SyncedConfigs;
import com.grahambartley.shared.config.spec.ConfigSpec;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.MinecraftServer;

public enum ScreenAccess {
  NO_WORLD,
  READ_ONLY,
  EDITABLE;

  public static ScreenAccess of(final boolean inSyncedWorld, final boolean canEdit) {
    if (!inSyncedWorld) {
      return NO_WORLD;
    }
    return canEdit ? EDITABLE : READ_ONLY;
  }

  public static ScreenAccess of(final MinecraftClient client, final ConfigSpec spec) {
    final boolean inWorld =
        client.player != null && client.world != null && SyncedConfigs.synced(spec);
    return of(
        inWorld,
        inWorld
            && ConfigAccess.canEdit(
                client.player.hasPermissionLevel(ConfigAccess.OPERATOR_LEVEL),
                Optional.ofNullable(client.getServer()).map(MinecraftServer::getHostProfile),
                client.player.getGameProfile()));
  }
}
