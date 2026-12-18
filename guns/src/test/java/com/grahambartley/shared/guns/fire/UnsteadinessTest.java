package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class UnsteadinessTest {

  private static final GunStats STATS =
      GunStats.DEFAULTS
          .with(GunStat.SETTLE_TICKS, 10)
          .with(GunStat.SHAKEN_TICKS, 20)
          .with(GunStat.STEADY_SPREAD, 1)
          .with(GunStat.MOVING_SPREAD, 6);

  private static final class Holder extends ArmorStandEntity {
    private boolean grounded = true;

    private Holder() {
      super(EntityType.ARMOR_STAND, null);
      age = 100;
    }

    @Override
    public boolean isOnGround() {
      return grounded;
    }
  }

  private static Holder standing() {
    return new Holder();
  }

  @ParameterizedTest(name = "{0} ticks still: {1}")
  @CsvSource({"0, 1", "5, 0.5", "10, 0", "40, 0"})
  @DisplayName("a holder who stands still settles from fully shaken to steady")
  void settles(final long still, final double share) {
    final Holder holder = standing();
    Unsteadiness.watch(holder, STATS, 1_000);
    assertEquals(share, Unsteadiness.share(holder, STATS, false, 1_000 + still), 1.0E-9);
  }

  @Test
  @DisplayName("moving shakes the holder again")
  void movingShakes() {
    final Holder holder = standing();
    Unsteadiness.watch(holder, STATS, 0);
    Unsteadiness.watch(holder, STATS, 20);
    holder.setPosition(1, 0, 0);
    assertEquals(1.0, Unsteadiness.share(holder, STATS, false, 21), 1.0E-9);
  }

  @Test
  @DisplayName("a holder off the ground never settles")
  void airborneShakes() {
    final Holder holder = standing();
    holder.grounded = false;
    Unsteadiness.watch(holder, STATS, 0);
    assertEquals(1.0, Unsteadiness.share(holder, STATS, false, 30), 1.0E-9);
  }

  @Test
  @DisplayName("being hurt shakes the holder for the shaken ticks")
  void hurtShakes() {
    final Holder holder = standing();
    holder.setAttacker(standing());
    Unsteadiness.watch(holder, STATS, 0);
    holder.age += 19;
    assertEquals(1.0, Unsteadiness.share(holder, STATS, false, 19), 1.0E-9);
    holder.age += 1;
    Unsteadiness.watch(holder, STATS, 20);
    assertEquals(0.5, Unsteadiness.share(holder, STATS, false, 24), 1.0E-9);
  }

  @Test
  @DisplayName("aiming while sneaking is steady at once on a gun that aims")
  void aimedSneaking() {
    final Holder holder = standing();
    holder.setSneaking(true);
    assertEquals(0.0, Unsteadiness.share(holder, STATS, true, 0), 1.0E-9);
    assertEquals(1.0, Unsteadiness.share(holder, STATS, false, 0), 1.0E-9);
  }
}
