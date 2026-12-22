package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.rule.RecoilKick;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record RecoilPayload(float up, float side, int settleTicks, float bloom)
    implements CustomPayload {

  public static final Id<RecoilPayload> ID = new Id<>(Guns.id("recoil"));

  public static final PacketCodec<RegistryByteBuf, RecoilPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.FLOAT,
          RecoilPayload::up,
          PacketCodecs.FLOAT,
          RecoilPayload::side,
          PacketCodecs.VAR_INT,
          RecoilPayload::settleTicks,
          PacketCodecs.FLOAT,
          RecoilPayload::bloom,
          RecoilPayload::new);

  public RecoilPayload(final RecoilKick kick, final int settleTicks, final double bloom) {
    this(kick.up(), kick.side(), settleTicks, (float) bloom);
  }

  public RecoilKick kick() {
    return new RecoilKick(up, side);
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
