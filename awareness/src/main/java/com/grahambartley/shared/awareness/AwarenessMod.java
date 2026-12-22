package com.grahambartley.shared.awareness;

import com.grahambartley.shared.awareness.api.AwarenessChannels;
import com.grahambartley.shared.awareness.api.AwarenessEvents;
import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.PairTable;
import com.grahambartley.shared.awareness.network.AwarenessPayload;
import com.grahambartley.shared.awareness.network.AwarenessSync;
import com.grahambartley.shared.awareness.option.AwarenessConfig;
import com.grahambartley.shared.awareness.sound.AwarenessSounds;
import com.grahambartley.shared.config.ConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;

public final class AwarenessMod implements ModInitializer {

  @Override
  public void onInitialize() {
    ConfigRegistry.register(AwarenessConfig.SPEC);
    AwarenessSounds.register();
    PayloadTypeRegistry.playS2C().register(AwarenessPayload.ID, AwarenessPayload.CODEC);
    ServerTickEvents.END_SERVER_TICK.register(AwarenessMod::tick);
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> clearAll());
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> {
          ChannelTables.all().forEach(table -> table.clearPlayer(handler.getPlayer().getUuid()));
          AwarenessSync.forget(handler.getPlayer().getUuid());
        });
    ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
        (player, origin, destination) -> AwarenessSync.reset(player));
    ServerPlayerEvents.AFTER_RESPAWN.register(
        (oldPlayer, newPlayer, alive) -> {
          if (oldPlayer.getWorld() != newPlayer.getWorld()) {
            AwarenessSync.reset(newPlayer);
          }
        });
    ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> unloaded(entity));
  }

  private static void tick(final MinecraftServer server) {
    server.getProfiler().push(Awareness.MOD_ID);
    final long now = server.getTicks();
    ChannelTables.all().forEach(table -> table.tick(now));
    AwarenessSync.tick(server);
    server.getProfiler().pop();
  }

  private static void unloaded(final Entity entity) {
    final Entity.RemovalReason reason = entity.getRemovalReason();
    if (reason != null && reason.shouldDestroy()) {
      final Watcher watcher = Watcher.of(entity);
      AwarenessChannels.all().forEach(channel -> channel.clear(watcher));
      AwarenessEvents.WATCHER_REMOVED.invoker().onRemoved(watcher);
    }
  }

  private static void clearAll() {
    ChannelTables.all().forEach(PairTable::clearAll);
    AwarenessSync.clear();
  }
}
