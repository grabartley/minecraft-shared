package com.grahambartley.shared.animation.sync;

import com.grahambartley.shared.animation.Animation;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.network.StartClipPayload;
import com.grahambartley.shared.animation.network.StopClipPayload;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ServerClips {

  @SuppressWarnings("UnstableApiUsage")
  private static final AttachmentType<ActivePlays> PLAYS =
      AttachmentRegistry.createDefaulted(Animation.id("plays"), ActivePlays::new);

  private ServerClips() {}

  public static void start(
      final ServerPlayerEntity player, final ClipPlay play, final boolean othersOnly) {
    final ActivePlays plays = plays(player);
    final boolean ownIsLeftOver =
        othersOnly
            && plays
                .on(play.channel().id(), now(player))
                .filter(shown -> !shown.shownToOthersOnly())
                .isPresent();
    if (plays.start(new ActivePlays.Active(play, now(player), othersOnly))) {
      send(player, new StartClipPayload(player.getId(), play, 0), othersOnly);
    }
    if (ownIsLeftOver) {
      sendTo(player, new StopClipPayload(player.getId(), play.channel().id()));
    }
  }

  @SuppressWarnings("UnstableApiUsage")
  public static void carry(final ServerPlayerEntity from, final ServerPlayerEntity to) {
    final ActivePlays plays = from.getAttached(PLAYS);
    if (plays == null) {
      return;
    }
    to.setAttached(PLAYS, plays);
    showOwn(to);
    PlayerLookup.tracking(to).stream()
        .filter(watcher -> watcher != to)
        .forEach(watcher -> showTo(to, watcher));
  }

  public static void stop(final ServerPlayerEntity player, final ClipChannel channel) {
    plays(player)
        .stop(channel.id())
        .ifPresent(
            stopped ->
                send(
                    player,
                    new StopClipPayload(player.getId(), channel.id()),
                    stopped.shownToOthersOnly()));
  }

  public static Optional<ClipPlay> playing(
      final ServerPlayerEntity player, final ClipChannel channel) {
    return plays(player).on(channel.id(), now(player)).map(ActivePlays.Active::play);
  }

  public static void showTo(final Entity tracked, final ServerPlayerEntity watcher) {
    if (tracked instanceof ServerPlayerEntity player) {
      final long now = now(player);
      plays(player).all(now).forEach(active -> resend(player, watcher, active, now));
    }
  }

  public static void showOwn(final ServerPlayerEntity player) {
    final long now = now(player);
    plays(player).all(now).stream()
        .filter(active -> !active.shownToOthersOnly())
        .forEach(active -> resend(player, player, active, now));
  }

  private static void resend(
      final ServerPlayerEntity player,
      final ServerPlayerEntity to,
      final ActivePlays.Active active,
      final long now) {
    sendTo(to, new StartClipPayload(player.getId(), active.play(), active.elapsed(now)));
  }

  @SuppressWarnings("UnstableApiUsage")
  private static ActivePlays plays(final ServerPlayerEntity player) {
    return player.getAttachedOrCreate(PLAYS);
  }

  private static long now(final ServerPlayerEntity player) {
    return player.server.getTicks();
  }

  private static void send(
      final ServerPlayerEntity player, final CustomPayload payload, final boolean othersOnly) {
    PlayerLookup.tracking(player).stream()
        .filter(watcher -> watcher != player)
        .forEach(watcher -> sendTo(watcher, payload));
    if (!othersOnly) {
      sendTo(player, payload);
    }
  }

  private static void sendTo(final ServerPlayerEntity to, final CustomPayload payload) {
    if (ServerPlayNetworking.canSend(to, payload.getId())) {
      ServerPlayNetworking.send(to, payload);
    }
  }
}
