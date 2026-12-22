package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

public record InteractPayload(Optional<BlockHitResult> block, int entity, Vec3d at)
    implements CustomPayload {

  public static final int NO_ENTITY = -1;
  public static final InteractPayload NOTHING =
      new InteractPayload(Optional.empty(), NO_ENTITY, Vec3d.ZERO);

  public static final Id<InteractPayload> ID = new Id<>(Guns.id("interact"));
  public static final PacketCodec<RegistryByteBuf, InteractPayload> CODEC =
      PacketCodec.of(InteractPayload::write, InteractPayload::read);

  public static InteractPayload block(final BlockHitResult hit) {
    return new InteractPayload(Optional.of(hit), NO_ENTITY, hit.getPos());
  }

  public static InteractPayload entity(final int id, final Vec3d at) {
    return new InteractPayload(Optional.empty(), id, at);
  }

  private void write(final RegistryByteBuf buf) {
    buf.writeBoolean(block.isPresent());
    block.ifPresent(buf::writeBlockHitResult);
    buf.writeVarInt(entity);
    buf.writeDouble(at.x);
    buf.writeDouble(at.y);
    buf.writeDouble(at.z);
  }

  private static InteractPayload read(final RegistryByteBuf buf) {
    final Optional<BlockHitResult> block =
        buf.readBoolean() ? Optional.of(buf.readBlockHitResult()) : Optional.empty();
    return new InteractPayload(
        block, buf.readVarInt(), new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()));
  }

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
