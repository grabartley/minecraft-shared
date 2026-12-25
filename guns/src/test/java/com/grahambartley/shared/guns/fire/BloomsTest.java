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

  @ParameterizedTest(name = "hip {0}, moving {1}: room {2}")
  @CsvSource({"3, 5, 2", "3, 3, 0", "5, 3, 0", "0, 0, 0"})
  @DisplayName("bloom has room up to the moving spread and never below nothing")
  void room(final double hip, final double moving, final double room) {
    final ArmorStandEntity holder = holder();
    final GunStats stats =
        STATS
            .with(GunStat.HIP_SPREAD, hip)
            .with(GunStat.MOVING_SPREAD, moving)
            .with(GunStat.BLOOM, 90);
    Blooms.shot(holder, stats, 0.0, 100);
    assertEquals(room, Blooms.current(holder, stats, 100), CLOSE);
  }

  @ParameterizedTest(name = "bloom {0}, aim share {1}: {2}")
  @CsvSource({"0, 0, 0.5", "1, 0, 1.5", "0, 1, 0", "1, 1, 1", "0, 0.5, 0.25", "1.8, 0, 2"})
  @DisplayName("each hip shot adds 0.5 degrees up to the room, and aimed shots add none")
  void afterShot(final double bloom, final double aimShare, final double after) {
    final ArmorStandEntity holder = holder();
    final GunStats stats = STATS.with(GunStat.MOVING_SPREAD, 5);
    Blooms.shot(holder, stats.with(GunStat.BLOOM, bloom), 0.0, 100);
    Blooms.shot(holder, stats, aimShare, 100);
    assertEquals(after, Blooms.current(holder, stats, 100), CLOSE);
  }

  @ParameterizedTest(name = "{0} degrees, {1} ticks later: {2}")
  @CsvSource({"2, 0, 2", "2, 5, 1", "2, 10, 0", "2, 40, 0", "1, 1, 0.8", "2, -3, 2"})
  @DisplayName("bloom shrinks by 4 degrees a second and stops at nothing")
  void recovered(final double bloom, final long ticks, final double left) {
    final ArmorStandEntity holder = holder();
    Blooms.shot(holder, STATS.with(GunStat.BLOOM, bloom), 0.0, 100);
    assertEquals(left, Blooms.current(holder, STATS, 100 + ticks), CLOSE);
  }

  @ParameterizedTest(name = "hip {0}, bloom {1}, moving {2}: {3}")
  @CsvSource({"3, 0, 5, 3", "3, 1, 5, 4", "3, 4, 5, 5", "5, 1, 5, 5", "5, 1, 3, 5"})
  @DisplayName("bloom widens the hip spread, never past the moving spread")
  void hip(final double hip, final double bloom, final double moving, final double spread) {
    assertEquals(spread, Blooms.hip(hip, bloom, moving), CLOSE);
  }
}
