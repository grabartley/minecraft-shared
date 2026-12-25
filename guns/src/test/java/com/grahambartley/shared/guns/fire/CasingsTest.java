package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.data.GunLooks;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class CasingsTest {

  private static GunSpec throwing(final GunSpec spec) {
    return TestGuns.looking(
        spec,
        new GunLooks(
            GunLooks.DEFAULTS.flashTexture(),
            Optional.empty(),
            Optional.of(Identifier.ofVanilla("gold_nugget")),
            GunEffects.NONE));
  }

  @Test
  @DisplayName("a revolver counts the casings left in it")
  void keeps() {
    final GunSpec revolver = throwing(TestGuns.revolver());
    final GunState twice = Casings.spent(revolver, Casings.spent(revolver, GunState.EMPTY));
    assertEquals(2, twice.spent());
  }

  @Test
  @DisplayName("a gun that throws its casings out, or has none, keeps nothing")
  void keepsNothing() {
    assertEquals(GunState.EMPTY, Casings.spent(throwing(TestGuns.servicePistol()), GunState.EMPTY));
    assertEquals(GunState.EMPTY, Casings.spent(TestGuns.revolver(), GunState.EMPTY));
  }

  @ParameterizedTest(name = "{0} every {1} ticks: after {2}")
  @CsvSource({"SEMI, 20, 0", "PUMP, 20, 10", "BOLT, 30, 15", "AUTOMATIC, 2, 0"})
  @DisplayName("a pump or bolt throws the casing out halfway to the next shot, the rest at once")
  void delay(final FireAction action, final double interval, final int ticks) {
    final GunSpec base = TestGuns.shotgun();
    assertEquals(
        ticks,
        Casings.delay(
            TestGuns.reshaped(base, action, base.water(), base.modSlots()),
            new GunStats(Map.of(GunStat.FIRE_INTERVAL, interval))));
  }
}
