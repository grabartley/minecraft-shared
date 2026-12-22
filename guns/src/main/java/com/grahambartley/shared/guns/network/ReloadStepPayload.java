package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Hand;

public record ReloadStepPayload(boolean mainHand, int stepsLeft, int ticks)
    implements CustomPayload {

  public static final Id<ReloadStepPayload> ID = new Id<>(Guns.id("reload_step"));

  public static final ReloadStepPayload ENDED = new ReloadStepPayload(true, 0, 0);

  public static final PacketCodec<RegistryByteBuf, ReloadStepPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.BOOL,
          ReloadStepPayload::mainHand,
          PacketCodecs.VAR_INT,
          ReloadStepPayload::stepsLeft,
          PacketCodecs.VAR_INT,
          ReloadStepPayload::ticks,
          ReloadStepPayload::new);

  public Hand hand() {
    return mainHand ? Hand.MAIN_HAND : Hand.OFF_HAND;
  }

  public boolean ended() {
    return stepsLeft <= 0;
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
