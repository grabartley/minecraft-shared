package com.grahambartley.shared.guns.data;

import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class GunDefinitions {

  private static GunData loaded = GunData.EMPTY;
  private static GunOverrides overrides = GunOverrides.NONE;
  private static GunData server = GunData.EMPTY;
  private static GunData client = GunData.EMPTY;

  private GunDefinitions() {}

  public static synchronized void loaded(final GunData data) {
    loaded = data;
    server = loaded.withOverrides(overrides);
  }

  public static synchronized void overrides(final GunOverrides next) {
    overrides = next;
    server = loaded.withOverrides(overrides);
  }

  public static synchronized GunOverrides overrides() {
    return overrides;
  }

  public static synchronized GunData loaded() {
    return loaded;
  }

  public static synchronized void client(final GunData data) {
    client = data;
  }

  public static synchronized GunData server() {
    return server;
  }

  public static synchronized GunData client() {
    return client;
  }

  public static GunData of(final boolean clientSide) {
    return clientSide ? client() : server();
  }

  public static GunData of(final World world) {
    return of(world.isClient());
  }

  public static Optional<GunSpec> gun(final World world, final Identifier id) {
    return of(world).gun(id);
  }
}
