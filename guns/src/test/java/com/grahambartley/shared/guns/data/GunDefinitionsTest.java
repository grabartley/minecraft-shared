package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.api.GunStat;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunDefinitionsTest {

  private static final Identifier PISTOL = Identifier.of("test", "pistol");
  private static final GunData DATA =
      new GunData(Map.of(PISTOL, TestGuns.wheellock()), Map.of(), Map.of());

  @AfterEach
  void reset() {
    GunDefinitions.overrides(GunOverrides.NONE);
    GunDefinitions.loaded(GunData.EMPTY);
    GunDefinitions.client(GunData.EMPTY);
  }

  @Test
  @DisplayName("the server sees loaded data with the world's overrides on top")
  void serverAppliesOverrides() {
    GunDefinitions.loaded(DATA);
    GunDefinitions.overrides(GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 12));
    assertEquals(DATA, GunDefinitions.loaded());
    assertEquals(
        12.0, GunDefinitions.server().gun(PISTOL).orElseThrow().stats().get(GunStat.DAMAGE));
    assertEquals(
        12.0, GunDefinitions.of(false).gun(PISTOL).orElseThrow().stats().get(GunStat.DAMAGE));
  }

  @Test
  @DisplayName("overrides read before the data loads still apply once it does")
  void overridesFirst() {
    GunDefinitions.overrides(GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 12));
    GunDefinitions.loaded(DATA);
    assertEquals(GunOverrides.NONE.with(PISTOL, GunStat.DAMAGE, 12), GunDefinitions.overrides());
    assertEquals(
        12.0, GunDefinitions.server().gun(PISTOL).orElseThrow().stats().get(GunStat.DAMAGE));
  }

  @Test
  @DisplayName("the client sees only what the server sent it")
  void clientIsSeparate() {
    GunDefinitions.loaded(DATA);
    assertEquals(GunData.EMPTY, GunDefinitions.client());
    assertEquals(Optional.empty(), GunDefinitions.of(true).gun(PISTOL));
    GunDefinitions.client(DATA);
    assertEquals(DATA, GunDefinitions.of(true));
  }
}
