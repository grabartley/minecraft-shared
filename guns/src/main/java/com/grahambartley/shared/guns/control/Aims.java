package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.state.PerHolder;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class Aims {

  private static final PerHolder<PlayerEntity, AimState> AIMS = new PerHolder<>();

  private Aims() {}

  public static void want(final PlayerEntity player, final boolean wanted) {
    if (wanted && AIMS.get(player).isEmpty()) {
      AIMS.put(player, new AimState());
    }
    AIMS.get(player).ifPresent(aim -> aim.want(wanted));
  }

  public static void steady(final PlayerEntity player, final boolean steady) {
    AIMS.get(player).ifPresent(aim -> aim.steady(steady));
  }

  public static boolean steadying(final PlayerEntity player) {
    return AIMS.get(player).map(AimState::steadying).orElse(false);
  }

  public static double share(final LivingEntity holder) {
    return holder instanceof PlayerEntity player
        ? AIMS.get(player).map(AimState::share).orElse(0.0)
        : 1.0;
  }

  public static boolean aiming(final PlayerEntity player) {
    return AIMS.get(player).map(AimState::raised).orElse(false);
  }

  public static boolean raising(final PlayerEntity player) {
    return AIMS.get(player).map(AimState::raising).orElse(false);
  }

  public static void follow(final PlayerEntity player, final AimState aim) {
    AIMS.put(player, aim);
  }

  public static void tick() {
    AIMS.keepIf((player, aim) -> player.getWorld().isClient() || advanced(player, aim));
  }

  private static boolean advanced(final PlayerEntity player, final AimState aim) {
    if (player.isRemoved() || !player.isAlive()) {
      return false;
    }
    if (aim.advance(player)) {
      player.setSprinting(false);
      return true;
    }
    return aim.active();
  }
}
