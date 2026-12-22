package com.grahambartley.shared.guns.state;

import com.grahambartley.shared.guns.Guns;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Unit;

public final class GunComponents {

  public static final ComponentType<GunState> STATE =
      Registry.register(
          Registries.DATA_COMPONENT_TYPE,
          Guns.id("gun"),
          ComponentType.<GunState>builder()
              .codec(GunState.CODEC)
              .packetCodec(GunState.PACKET_CODEC)
              .build());

  public static final ComponentType<Unit> LIGHT_ON =
      Registry.register(
          Registries.DATA_COMPONENT_TYPE,
          Guns.id("light_on"),
          ComponentType.<Unit>builder()
              .codec(Codec.unit(Unit.INSTANCE))
              .packetCodec(PacketCodec.unit(Unit.INSTANCE))
              .build());

  private GunComponents() {}

  public static void register() {}

  public static GunState state(final ItemStack gun) {
    return legacy(gun)
        .map(LegacyGunState::moved)
        .orElseGet(() -> gun.getOrDefault(STATE, GunState.EMPTY));
  }

  public static void set(final ItemStack gun, final GunState state) {
    Adoptions.components().forEach(gun::remove);
    gun.set(STATE, state);
  }

  public static boolean migrate(final ItemStack gun) {
    final Optional<LegacyGunState> legacy = legacy(gun);
    if (legacy.isEmpty()) {
      return false;
    }
    set(gun, legacy.get().moved());
    return true;
  }

  private static Optional<LegacyGunState> legacy(final ItemStack gun) {
    for (final ComponentType<LegacyGunState> type : Adoptions.components()) {
      final LegacyGunState state = gun.get(type);
      if (state != null) {
        return Optional.of(state);
      }
    }
    return Optional.empty();
  }
}
