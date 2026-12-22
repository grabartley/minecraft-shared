package com.grahambartley.shared.guns.control;

import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class Aims {

  private static final Map<PlayerEntity, AimState> AIMS =
      Collections.synchronizedMap(new WeakHashMap<>());

  private Aims() {}

  public static void want(final PlayerEntity player, final boolean wanted) {
    if (wanted) {
      AIMS.computeIfAbsent(player, key -> new AimState()).want(true);
    } else {
      final AimState aim = AIMS.get(player);
      if (aim != null) {
        aim.want(false);
      }
    }
  }

  public static double share(final LivingEntity holder) {
    if (!(holder instanceof PlayerEntity player)) {
      return 1.0;
    }
    final AimState aim = AIMS.get(player);
    return aim == null ? 0.0 : aim.share();
  }

  public static boolean aiming(final PlayerEntity player) {
    final AimState aim = AIMS.get(player);
    return aim != null && aim.raised();
  }

  public static void tick() {
    synchronized (AIMS) {
      final Iterator<Map.Entry<PlayerEntity, AimState>> aims = AIMS.entrySet().iterator();
      while (aims.hasNext()) {
        final Map.Entry<PlayerEntity, AimState> entry = aims.next();
        final PlayerEntity player = entry.getKey();
        if (player.isRemoved() || !player.isAlive()) {
          aims.remove();
        } else if (entry.getValue().advance(player)) {
          player.setSprinting(false);
        } else if (!entry.getValue().active()) {
          aims.remove();
        }
      }
    }
  }

  public static void clear() {
    AIMS.clear();
  }
}
