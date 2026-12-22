package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunShooting;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class Bursts {

  private static final class Burst {
    private final LivingEntity shooter;
    private final Hand hand;
    private final ItemStack gun;
    private final int gap;
    private int left;
    private long lastShot;

    private Burst(
        final LivingEntity shooter,
        final Hand hand,
        final ItemStack gun,
        final int shots,
        final int gap,
        final long firedAt) {
      this.shooter = shooter;
      this.hand = hand;
      this.gun = gun;
      this.left = shots;
      this.gap = gap;
      this.lastShot = firedAt;
    }
  }

  private static final List<Burst> BURSTS = new ArrayList<>();

  private Bursts() {}

  public static synchronized void start(
      final ServerWorld world,
      final LivingEntity shooter,
      final Hand hand,
      final ItemStack gun,
      final int moreShots,
      final int gap) {
    if (moreShots > 0) {
      BURSTS.add(new Burst(shooter, hand, gun, moreShots, Math.max(1, gap), world.getTime()));
    }
  }

  public static synchronized void tick() {
    final Iterator<Burst> bursts = BURSTS.iterator();
    while (bursts.hasNext()) {
      final Burst burst = bursts.next();
      if (!burst.shooter.isAlive()
          || burst.shooter.isRemoved()
          || burst.shooter.getStackInHand(burst.hand) != burst.gun
          || !(burst.shooter.getWorld() instanceof ServerWorld world)) {
        bursts.remove();
        continue;
      }
      final long now = world.getTime();
      if (!due(now, burst.lastShot, burst.gap)) {
        continue;
      }
      burst.left--;
      burst.lastShot = now;
      final GunShooting.Outcome outcome =
          Shooting.fire(world, burst.shooter, burst.hand, burst.gun, 0.0F, null);
      if (outcome != GunShooting.Outcome.FIRED || burst.left <= 0) {
        bursts.remove();
      }
    }
  }

  public static boolean due(final long now, final long lastShot, final int gap) {
    return now - lastShot >= gap;
  }

  public static synchronized void clear() {
    BURSTS.clear();
  }
}
