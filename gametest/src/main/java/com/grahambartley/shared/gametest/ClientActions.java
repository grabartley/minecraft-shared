package com.grahambartley.shared.gametest;

import com.grahambartley.shared.gametest.mixin.ChunkDataSenderAccessor;
import com.grahambartley.shared.gametest.mixin.ServerPlayNetworkHandlerAccessor;
import java.util.List;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.minecraft.network.message.ChatVisibility;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import net.minecraft.network.packet.c2s.play.AcknowledgeChunksC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.TeleportConfirmC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class ClientActions {

  private static final double FACE_OFFSET = 0.5;
  private static final int FIRST_SEQUENCE = 0;
  private static final float CHUNKS_PER_TICK = 64.0F;

  private ClientActions() {}

  public static void declareChannels(ServerPlayerEntity player, Identifier... channels) {
    declareChannels(player.networkHandler, List.of(channels));
  }

  static void declareChannels(ServerPlayNetworkHandler handler, List<Identifier> channels) {
    handler.onCustomPayload(
        new CustomPayloadC2SPacket(
            new RegistrationPayload(RegistrationPayload.REGISTER, List.copyOf(channels))));
  }

  public static void confirmTeleports(ServerPlayerEntity player) {
    ServerPlayNetworkHandlerAccessor handler =
        (ServerPlayNetworkHandlerAccessor) player.networkHandler;
    if (handler.getPendingTeleportPos() != null) {
      player.networkHandler.onTeleportConfirm(
          new TeleportConfirmC2SPacket(handler.getPendingTeleportId()));
    }
  }

  public static void watchSurroundings(ServerPlayerEntity player) {
    int waiting =
        ((ChunkDataSenderAccessor) player.networkHandler.chunkDataSender)
            .getUnacknowledgedBatches();
    for (int batch = 0; batch < waiting; batch++) {
      player.networkHandler.onAcknowledgeChunks(new AcknowledgeChunksC2SPacket(CHUNKS_PER_TICK));
    }
    player.getServerWorld().getChunkManager().updatePosition(player);
  }

  public static int sequenceToAcknowledge(ServerPlayerEntity player) {
    return ((ServerPlayNetworkHandlerAccessor) player.networkHandler).getSequenceToAcknowledge();
  }

  public static ServerPlayerEntity respawn(ServerPlayerEntity player) {
    if (player.getHealth() > 0.0F) {
      throw new IllegalArgumentException(
          player.getGameProfile().getName() + " is alive, and the game only respawns dead players");
    }
    ServerPlayNetworkHandler handler = player.networkHandler;
    handler.onClientStatus(new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.PERFORM_RESPAWN));
    confirmTeleports(handler.player);
    return handler.player;
  }

  public static void useOn(
      TestContext context, ServerPlayerEntity player, BlockPos relative, Direction side) {
    BlockPos absolute = context.getAbsolutePos(relative);
    Direction absoluteSide = context.getRotation().rotate(side);
    Vec3d point =
        Vec3d.ofCenter(absolute).add(Vec3d.of(absoluteSide.getVector()).multiply(FACE_OFFSET));
    player.networkHandler.onPlayerInteractBlock(
        new PlayerInteractBlockC2SPacket(
            Hand.MAIN_HAND,
            new BlockHitResult(point, absoluteSide, absolute, false),
            FIRST_SEQUENCE));
  }

  public static void command(ServerPlayerEntity player, String command) {
    player.getServer().getCommandManager().executeWithPrefix(player.getCommandSource(), command);
  }

  public static void setChatVisibility(ServerPlayerEntity player, ChatVisibility visibility) {
    SyncedClientOptions base = SyncedClientOptions.createDefault();
    player.setClientOptions(
        new SyncedClientOptions(
            base.language(),
            base.viewDistance(),
            visibility,
            base.chatColorsEnabled(),
            base.playerModelParts(),
            base.mainArm(),
            base.filtersText(),
            base.allowsServerListing()));
  }
}
