package com.grahambartley.shared.gore.spray;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record Spray(
    int drops, double height, double speed, double spread, boolean allAround, int pools) {

  public static final Spray NONE = new Spray(0, 0.0, 0.0, 0.0, false, 0);
  public static final Spray SEVER = new Spray(40, 0.75, 0.26, 0.09, false, 1);
  public static final Spray SHOT = new Spray(12, 0.6, 0.2, 0.04, false, 0);
  public static final Spray SCATTER = new Spray(36, 0.55, 0.42, 0.08, false, 1);

  public static final PacketCodec<ByteBuf, Spray> PACKET_CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          Spray::drops,
          PacketCodecs.DOUBLE,
          Spray::height,
          PacketCodecs.DOUBLE,
          Spray::speed,
          PacketCodecs.DOUBLE,
          Spray::spread,
          PacketCodecs.BOOL,
          Spray::allAround,
          PacketCodecs.VAR_INT,
          Spray::pools,
          Spray::new);

  public Spray {
    drops = Math.max(0, drops);
    pools = Math.max(0, pools);
  }
}
