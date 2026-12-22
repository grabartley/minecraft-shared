package com.grahambartley.shared.animation.client.play;

import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.api.PlayingClip;
import com.grahambartley.shared.animation.client.clip.ClipFiles;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import com.grahambartley.shared.animation.client.clip.ClipVariables;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

public final class ClientPlays {

  private static final PlayStage STAGE = new PlayStage(ClientPlays::clips);

  private ClientPlays() {}

  public static void start(
      final int entityId, final ClipPlay play, final int elapsed, final PlayedBy by) {
    ClipFiles.LOADED.has(play.clip());
    enterWorld();
    STAGE.start(entityId, play, elapsed, by);
  }

  public static void stop(final int entityId, final Identifier channel, final PlayedBy by) {
    enterWorld();
    STAGE.stop(entityId, channel, by);
  }

  public static ClipPose pose(final AbstractClientPlayerEntity player, final float tickDelta) {
    return STAGE.pose(player.getId(), tickDelta);
  }

  public static List<PlayingClip> playing(
      final AbstractClientPlayerEntity player, final float tickDelta) {
    return STAGE.playing(player.getId(), tickDelta);
  }

  public static void tick() {
    enterWorld();
    STAGE.tick();
  }

  public static void forget(final Entity unloaded) {
    if (unloaded instanceof PlayerEntity) {
      STAGE.forget(unloaded.getId());
    }
  }

  private static void enterWorld() {
    STAGE.enter(MinecraftClient.getInstance().world);
  }

  private static ClipSource clips(final int entityId, final float tickDelta) {
    final ClientWorld world = MinecraftClient.getInstance().world;
    if (world != null
        && world.getEntityById(entityId) instanceof AbstractClientPlayerEntity player) {
      ClipVariables.readFor(player, tickDelta);
      return new HandedClips(ClipFiles.LOADED, player.getMainArm());
    }
    return new HandedClips(ClipFiles.LOADED, Arm.RIGHT);
  }
}
