package com.grahambartley.shared.guns.item;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;

public final class GunHolds {

  public enum Hold {
    TRIGGER,
    AUTOMATIC,
    RELOAD,
    KEYED_RELOAD,
    CLEAR,
    CLEAN
  }

  private static final Map<LivingEntity, Hold> HOLDS = new MapMaker().weakKeys().makeMap();

  private GunHolds() {}

  public static void hold(final LivingEntity holder, final Hold hold) {
    HOLDS.put(holder, hold);
  }

  public static Optional<Hold> of(final LivingEntity holder) {
    return Optional.ofNullable(HOLDS.get(holder));
  }

  public static boolean is(final LivingEntity holder, final Hold hold) {
    return HOLDS.get(holder) == hold;
  }

  public static void release(final LivingEntity holder) {
    HOLDS.remove(holder);
  }
}
