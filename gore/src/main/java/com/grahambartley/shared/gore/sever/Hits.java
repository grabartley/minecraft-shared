package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.spray.SprayNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

public final class Hits {

  private Hits() {}

  public static void register() {
    ServerLivingEntityEvents.AFTER_DAMAGE.register(
        (entity, source, base, taken, blocked) -> {
          if (blocked || taken <= 0.0F) {
            return;
          }
          final Blow blow = BlowReading.read(source, entity);
          Severing.onHit(entity, source, blow, taken);
          SprayNetworking.onHit(entity, source, blow);
        });
    ServerLivingEntityEvents.AFTER_DEATH.register(
        (entity, source) -> {
          if (!entity.getWorld().isClient()) {
            SprayNetworking.onHit(entity, source, BlowReading.read(source, entity));
          }
        });
  }
}
