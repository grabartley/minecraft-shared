package com.grahambartley.shared.menus.recipe;

import com.grahambartley.shared.menus.MenusModule;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record FillGridPayload(Identifier recipe, boolean asManyAsFit) implements CustomPayload {

  public static final CustomPayload.Id<FillGridPayload> ID =
      new CustomPayload.Id<>(MenusModule.id("fill_grid"));

  public static final PacketCodec<RegistryByteBuf, FillGridPayload> CODEC =
      PacketCodec.tuple(
          Identifier.PACKET_CODEC,
          FillGridPayload::recipe,
          PacketCodecs.BOOL,
          FillGridPayload::asManyAsFit,
          FillGridPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
