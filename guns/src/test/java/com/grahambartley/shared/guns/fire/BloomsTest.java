package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class BloomsTest {

  private static final double CLOSE = 1.0E-9;
  private static final GunStats STATS =
      GunStats.DEFAULTS
          .with(GunStat.HIP_SPREAD, 3)
          .with(GunStat.MOVING_SPREAD, 6)
          .with(GunStat.BLOOM, 0.5)
          .with(GunStat.BLOOM_RECOVERY, 4);

  private static ArmorStandEntity holder() {
    return new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  }

  @Test
  @DisplayName("a holder that never fired has no bloom")
  void none() {
    assertEquals(0.0, Blooms.current(holder(), STATS, 100), CLOSE);
  }

  @Test
  @DisplayName("each hip shot adds the gun's bloom")
  void adds() {
    final ArmorStandEntity holder = holder();
    Blooms.shot(holder, STATS, 0.0, 100);
    Blooms.shot(holder, STATS, 0.0, 100);
    assertEquals(1.0, Blooms.current(holder, STATS, 100), CLOSE);
  }

  @ParameterizedTest(name = "{0} ticks later: {1}")
  @CsvSource({"0, 1", "2, 0.6", "5, 0", "100, 0"})
  @DisplayName("bloom fades by the recovery rate each second after the last shot")
  void recovers(final long later, final double bloom) {
    final ArmorStandEntity holder = holder();
    Blooms.shot(holder, STATS, 0.0, 100);
    Blooms.shot(holder, STATS, 0.0, 100);
    assertEquals(bloom, Blooms.current(holder, STATS, 100 + later), CLOSE);
  }

  @Test
  @DisplayName("a shot builds on what is left of the bloom, not on the old peak")
  void buildsOnWhatIsLeft() {
    final ArmorStandEntity holder = holder();
    Blooms.shot(holder, STATS, 0.0, 100);
    Blooms.shot(holder, STATS, 0.0, 100);
    Blooms.shot(holder, STATS, 0.0, 102);
    assertEquals(1.1, Blooms.current(holder, STATS, 102), CLOSE);
  }

  @ParameterizedTest(name = "aimed share {0}: {1}")
  @CsvSource({"0, 0.5", "0.5, 0.25", "1, 0"})
  @DisplayName("aiming down the sights holds the bloom back")
  void aimedShots(final double aimShare, final double bloom) {
    final ArmorStandEntity holder = holder();
    Blooms.shot(holder, STATS, aimShare, 100);
    assertEquals(bloom, Blooms.current(holder, STATS, 100), CLOSE);
  }

  @Test
  @DisplayName("bloom never grows past the moving spread")
  void capped() {
    final ArmorStandEntity holder = holder();
    for (int shot = 0; shot < 20; shot++) {
      Blooms.shot(holder, STATS, 0.0, 100);
    }
    assertEquals(3.0, Blooms.current(holder, STATS, 100), CLOSE);
  }

  @Test
  @DisplayName("a singleplayer client and server player share an id but not their bloom")
  void sameIdIsNotTheSameHolder() {
    final ArmorStandEntity server = holder();
    final ArmorStandEntity client = holder();
    client.setId(server.getId());
    Blooms.shot(server, STATS, 0.0, 100);
    assertEquals(0.5, Blooms.current(server, STATS, 100), CLOSE);
    assertEquals(0.0, Blooms.current(client, STATS, 100), CLOSE);
  }
}
