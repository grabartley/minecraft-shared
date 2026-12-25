package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class UnsteadinessTest {

  private static final GunStats STATS =
      GunStats.DEFAULTS
          .with(GunStat.SETTLE_TICKS, 10)
          .with(GunStat.SHAKEN_TICKS, 20)
          .with(GunStat.AIMED_SPREAD, 1)
          .with(GunStat.HIP_SPREAD, 3)
          .with(GunStat.MOVING_SPREAD, 6);

  private static final class Holder extends ArmorStandEntity {
    private boolean grounded = true;

    private Holder() {
      super(EntityType.ARMOR_STAND, null);
    }

    @Override
    public boolean isOnGround() {
      return grounded;
    }
  }

  private static Holder settled(final long at) {
    final Holder holder = new Holder();
    Unsteadiness.watch(holder, STATS, at - 100);
    Unsteadiness.watch(holder, STATS, at);
    return holder;
  }

  @ParameterizedTest(name = "aimed share {0}: {1}")
  @CsvSource({"0, 3", "0.5, 2", "1, 1"})
  @DisplayName("standing still, spread moves evenly from hip to aimed as the gun is raised")
  void stillSpread(final double aimShare, final float spread) {
    final Holder holder = settled(1_000);
    assertEquals(spread, Unsteadiness.spread(holder, STATS, aimShare, 1_000), 1.0E-5F);
  }

  @ParameterizedTest(name = "{0} ticks after the first look: {1}")
  @CsvSource({"0, 6", "5, 4.5", "10, 3", "40, 3"})
  @DisplayName("a holder first seen settles from the moving spread to the hip spread")
  void settles(final long later, final float spread) {
    final Holder holder = new Holder();
    Unsteadiness.watch(holder, STATS, 1_000);
    assertEquals(spread, Unsteadiness.spread(holder, STATS, 0.0, 1_000 + later), 1.0E-5F);
  }

  @Test
  @DisplayName("moving from the hip uses the moving spread")
  void movingHip() {
    final Holder holder = settled(20);
    holder.setPosition(1, 0, 0);
    assertEquals(6.0F, Unsteadiness.spread(holder, STATS, 0.0, 21), 1.0E-5F);
  }

  @Test
  @DisplayName("walking while aimed doubles the aimed spread, never past hip")
  void walkingAimed() {
    final Holder holder = settled(20);
    holder.setPosition(0.2, 0, 0);
    assertEquals(2.0F, Unsteadiness.spread(holder, STATS, 1.0, 21), 1.0E-5F);
    final GunStats tight = STATS.with(GunStat.HIP_SPREAD, 1.5);
    final Holder other = new Holder();
    Unsteadiness.watch(other, tight, 0);
    Unsteadiness.watch(other, tight, 100);
    other.setPosition(0.2, 0, 0);
    assertEquals(1.5F, Unsteadiness.spread(other, tight, 1.0, 101), 1.0E-5F);
  }

  @Test
  @DisplayName("stopping after a walk while aimed is steady again at once")
  void stopAimed() {
    final Holder holder = settled(20);
    holder.setPosition(0.2, 0, 0);
    Unsteadiness.watch(holder, STATS, 21);
    assertEquals(1.0F, Unsteadiness.spread(holder, STATS, 1.0, 22), 1.0E-5F);
  }

  @ParameterizedTest(name = "{0} ticks after a walk: {1}")
  @CsvSource({"0, 5", "5, 3", "10, 1", "40, 1"})
  @DisplayName("a gun with its own aimed moving spread settles from it to the aimed spread")
  void ownAimedMovingSpread(final long later, final float spread) {
    final GunStats stats = STATS.with(GunStat.AIMED_MOVING_SPREAD, 5.0);
    final Holder holder = settled(20);
    holder.setPosition(0.2, 0, 0);
    Unsteadiness.watch(holder, stats, 21);
    assertEquals(spread, Unsteadiness.spread(holder, stats, 1.0, 21 + later), 1.0E-5F);
  }

  @ParameterizedTest(name = "aimed share {0}: {1}")
  @CsvSource({"0, 6", "0.5, 5.5", "1, 5"})
  @DisplayName("raising a gun on the move goes evenly from the moving to the aimed moving spread")
  void raisedOnTheMove(final double aimShare, final float spread) {
    final GunStats stats = STATS.with(GunStat.AIMED_MOVING_SPREAD, 5.0);
    final Holder holder = settled(20);
    holder.setPosition(0.2, 0, 0);
    assertEquals(spread, Unsteadiness.spread(holder, stats, aimShare, 21), 1.0E-5F);
  }

  @ParameterizedTest(name = "aimed moving spread {0}, {1} ticks after the hit: {2}")
  @CsvSource({"0, 0, 6", "5, 0, 6", "0, 24, 3.5", "5, 24, 3.5", "0, 29, 1", "5, 29, 1"})
  @DisplayName("a hit while standing still spreads the same whatever the aimed moving spread")
  void hitStandingStill(final double aimedMoving, final long later, final float spread) {
    final GunStats stats = STATS.with(GunStat.AIMED_MOVING_SPREAD, aimedMoving);
    final Holder holder = settled(100);
    holder.hurtTime = 10;
    Unsteadiness.watch(holder, stats, 101);
    holder.hurtTime = 0;
    Unsteadiness.watch(holder, stats, 120);
    assertEquals(
        spread, Unsteadiness.spread(holder, stats, 1.0, Math.max(120, 101 + later)), 1.0E-5F);
  }

  @ParameterizedTest(name = "aimed moving spread {0}")
  @ValueSource(doubles = {0, 5})
  @DisplayName("jumping uses the moving spread, aimed or not")
  void airborne(final double aimedMoving) {
    final GunStats stats = STATS.with(GunStat.AIMED_MOVING_SPREAD, aimedMoving);
    final Holder holder = settled(20);
    holder.grounded = false;
    assertEquals(6.0F, Unsteadiness.spread(holder, stats, 1.0, 21), 1.0E-5F);
    assertEquals(6.0F, Unsteadiness.spread(holder, stats, 0.0, 22), 1.0E-5F);
  }

  @Test
  @DisplayName("a hit shakes the holder for 20 ticks, then the spread settles over the settle time")
  void hit() {
    final Holder holder = settled(100);
    holder.hurtTime = 10;
    Unsteadiness.watch(holder, STATS, 101);
    holder.hurtTime = 0;
    Unsteadiness.watch(holder, STATS, 120);
    assertEquals(6.0F, Unsteadiness.spread(holder, STATS, 1.0, 120), 1.0E-5F);
    assertEquals(3.5F, Unsteadiness.spread(holder, STATS, 1.0, 125), 1.0E-5F);
    assertEquals(1.0F, Unsteadiness.spread(holder, STATS, 1.0, 130), 1.0E-5F);
  }

  @ParameterizedTest(name = "aimed share {0}: {1}")
  @CsvSource({"0, 4", "0.5, 2.5", "1, 1"})
  @DisplayName("bloom from recent shots widens the hip spread but not the aimed spread")
  void bloomWidensHip(final double aimShare, final float spread) {
    final Holder holder = settled(1_000);
    Blooms.shot(holder, STATS, 0.0, 1_000);
    Blooms.shot(holder, STATS, 0.0, 1_000);
    assertEquals(spread, Unsteadiness.spread(holder, STATS, aimShare, 1_000), 1.0E-5F);
  }
}
