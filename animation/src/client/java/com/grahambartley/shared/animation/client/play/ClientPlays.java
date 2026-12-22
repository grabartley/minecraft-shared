package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.api.PlayingClip;
import com.grahambartley.shared.animation.client.clip.ClipFiles;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

public final class ClientPlays {

  private static final Map<Integer, PlayerPlays> PLAYS = new HashMap<>();
  private static ClientWorld world;
  private static long ticks;

  private ClientPlays() {}

  public static void start(final int entityId, final ClipPlay play, final int elapsed) {
    followWorld();
    if (ClipFiles.LOADED.has(play.clip())) {
      PLAYS
          .computeIfAbsent(entityId, id -> new PlayerPlays())
          .start(play, ticks, elapsed, clips(entityId));
    }
  }

  public static void stop(final int entityId, final Identifier channel) {
    followWorld();
    final PlayerPlays plays = PLAYS.get(entityId);
    if (plays != null) {
      plays.stop(channel, ticks, clips(entityId));
    }
  }

  public static ClipPose pose(final AbstractClientPlayerEntity player, final float tickDelta) {
    final PlayerPlays plays = PLAYS.get(player.getId());
    return plays == null
        ? ClipPose.REST
        : plays.pose((double) ticks + tickDelta, clips(player.getId()));
  }

  public static List<PlayingClip> playing(
      final AbstractClientPlayerEntity player, final float tickDelta) {
    final PlayerPlays plays = PLAYS.get(player.getId());
    return plays == null
        ? List.of()
        : plays.playing((double) ticks + tickDelta, clips(player.getId()));
  }

  public static void tick() {
    ticks++;
    followWorld();
    PLAYS.entrySet().removeIf(plays -> plays.getValue().finished(ticks, ClipFiles.LOADED));
  }

  public static void forget(final Entity unloaded) {
    if (unloaded instanceof PlayerEntity) {
      PLAYS.remove(unloaded.getId());
    }
  }

  private static void followWorld() {
    final ClientWorld current = MinecraftClient.getInstance().world;
    if (current != world) {
      world = current;
      PLAYS.clear();
    }
  }

  private static ClipSource clips(final int entityId) {
    final Entity player = world == null ? null : world.getEntityById(entityId);
    return new HandedClips(
        ClipFiles.LOADED, player instanceof PlayerEntity found ? found.getMainArm() : Arm.RIGHT);
  }
}
