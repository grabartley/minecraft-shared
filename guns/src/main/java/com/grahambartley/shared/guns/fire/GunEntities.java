package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class GunEntities {

  static final float SIZE = 0.15F;
  static final int TRACKING_CHUNKS = 4;
  static final int TRACKING_INTERVAL = 20;

  public static final EntityType<BulletEntity> BULLET =
      Registry.register(
          Registries.ENTITY_TYPE,
          Guns.id("bullet"),
          EntityType.Builder.<BulletEntity>create(BulletEntity::new, SpawnGroup.MISC)
              .dimensions(SIZE, SIZE)
              .maxTrackingRange(TRACKING_CHUNKS)
              .trackingTickInterval(TRACKING_INTERVAL)
              .build("bullet"));

  private GunEntities() {}

  public static void register() {}
}
