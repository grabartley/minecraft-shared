package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.state.PerHolder;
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

  private static final PerHolder<LivingEntity, Hold> HOLDS = new PerHolder<>();

  private GunHolds() {}

  public static void hold(final LivingEntity holder, final Hold hold) {
    HOLDS.put(holder, hold);
  }

  public static Optional<Hold> of(final LivingEntity holder) {
    return HOLDS.get(holder);
  }

  public static boolean is(final LivingEntity holder, final Hold hold) {
    return of(holder).filter(held -> held == hold).isPresent();
  }

  public static void release(final LivingEntity holder) {
    HOLDS.remove(holder);
  }
}
