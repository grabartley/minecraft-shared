package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.Vec3d;

public record TracerPayload(Vec3d from, List<Vec3d> ends, int ticks, int color)
    implements CustomPayload {

  public static final Id<TracerPayload> ID = new Id<>(Guns.id("tracer"));

  private static final PacketCodec<ByteBuf, Vec3d> POINT =
      PacketCodec.tuple(
          PacketCodecs.DOUBLE,
          Vec3d::getX,
          PacketCodecs.DOUBLE,
          Vec3d::getY,
          PacketCodecs.DOUBLE,
          Vec3d::getZ,
          Vec3d::new);

  public static final PacketCodec<RegistryByteBuf, TracerPayload> CODEC =
      PacketCodec.tuple(
          POINT,
          TracerPayload::from,
          POINT.collect(PacketCodecs.toList()),
          TracerPayload::ends,
          PacketCodecs.VAR_INT,
          TracerPayload::ticks,
          PacketCodecs.INTEGER,
          TracerPayload::color,
          TracerPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
