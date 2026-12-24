package com.grahambartley.shared.grapple.network;

import com.grahambartley.shared.grapple.Grapple;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record PullStartedPayload(int playerId, Identifier pull, Vec3d target)
    implements CustomPayload {

  public static final Id<PullStartedPayload> ID = new Id<>(Grapple.id("pull_started"));

  private static final PacketCodec<RegistryByteBuf, Vec3d> POINT =
      PacketCodec.tuple(
          PacketCodecs.DOUBLE,
          Vec3d::getX,
          PacketCodecs.DOUBLE,
          Vec3d::getY,
          PacketCodecs.DOUBLE,
          Vec3d::getZ,
          Vec3d::new);

  public static final PacketCodec<RegistryByteBuf, PullStartedPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          PullStartedPayload::playerId,
          Identifier.PACKET_CODEC,
          PullStartedPayload::pull,
          POINT,
          PullStartedPayload::target,
          PullStartedPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
