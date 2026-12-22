package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.client.SyncedConfigs;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.integrated.IntegratedServer;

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

  public static ScreenAccess of(final MinecraftClient client, final DeclaredSpec spec) {
    final IntegratedServer server = client.getServer();
    final boolean inWorld =
        client.player != null && client.world != null && SyncedConfigs.synced(spec);
    return of(
        inWorld,
        inWorld
            && ConfigAccess.canEdit(
                client.player.hasPermissionLevel(ConfigAccess.OPERATOR_LEVEL),
                server != null && server.isHost(client.player.getGameProfile())));
  }
}
