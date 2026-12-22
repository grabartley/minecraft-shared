package com.grahambartley.shared.guns.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.LegacySettings;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunOverrides;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LegacyReadingTest {

  private static final Identifier PISTOL = Identifier.of("test", "pistol");
  private static final Identifier MUSKET = Identifier.of("test", "musket");
  private static final GunData DATA =
      new GunData(
          Map.of(PISTOL, TestGuns.wheellock(), MUSKET, TestGuns.shotgun()), Map.of(), Map.of());
  private static final LegacySettings SETTINGS =
      new LegacySettings(
          "old-mod.json",
          "guns",
          Map.of(
              "pistolDamage", List.of(LegacySettings.Target.of(PISTOL, GunStat.DAMAGE)),
              "reloadSeconds",
                  List.of(
                      new LegacySettings.Target(PISTOL, GunStat.RELOAD_TICKS, 20),
                      new LegacySettings.Target(MUSKET, GunStat.RELOAD_TICKS, 20)),
              "misfires",
                  List.of(
                      LegacySettings.Target.of(PISTOL, GunStat.FAILURES),
                      LegacySettings.Target.of(
                          Identifier.of("test", "cannon"), GunStat.FAILURES))));

  private static JsonObject json(final String text) {
    return JsonParser.parseString(text).getAsJsonObject();
  }

  @Test
  @DisplayName("each old key moves to every gun stat it set, scaled to the new unit")
  void moves() {
    final GunOverrides moved =
        LegacyReading.read(
            SETTINGS,
            json("{\"guns\": {\"pistolDamage\": 12, \"reloadSeconds\": 4, \"misfires\": false}}"),
            DATA,
            GunOverrides.NONE);
    assertEquals(
        Map.of(
            PISTOL, Map.of(GunStat.DAMAGE, 12.0, GunStat.RELOAD_TICKS, 80.0, GunStat.FAILURES, 0.0),
            MUSKET, Map.of(GunStat.RELOAD_TICKS, 80.0)),
        moved.guns());
  }

  @Test
  @DisplayName("an old value that matches the gun's own is not kept as an override")
  void skipsDefaults() {
    final GunOverrides moved =
        LegacyReading.read(
            SETTINGS,
            json("{\"guns\": {\"pistolDamage\": 9, \"misfires\": true}}"),
            DATA,
            GunOverrides.NONE);
    assertEquals(GunOverrides.NONE, moved);
  }

  @Test
  @DisplayName("a missing section, a wrong type or an unknown key changes nothing")
  void ignoresTheRest() {
    final GunOverrides into = GunOverrides.NONE.with(MUSKET, GunStat.CONE, 10);
    assertEquals(into, LegacyReading.read(SETTINGS, json("{}"), DATA, into));
    assertEquals(into, LegacyReading.read(SETTINGS, json("{\"guns\": 3}"), DATA, into));
    assertEquals(
        into,
        LegacyReading.read(
            SETTINGS,
            json("{\"guns\": {\"pistolDamage\": \"high\", \"bayonet\": 2, \"misfires\": [1]}}"),
            DATA,
            into));
  }

  @Test
  @DisplayName("moved values add to the overrides already read")
  void addsToEarlier() {
    final GunOverrides into = GunOverrides.NONE.with(MUSKET, GunStat.CONE, 10);
    final GunOverrides moved =
        LegacyReading.read(SETTINGS, json("{\"guns\": {\"pistolDamage\": 12}}"), DATA, into);
    assertEquals(
        Map.of(MUSKET, Map.of(GunStat.CONE, 10.0), PISTOL, Map.of(GunStat.DAMAGE, 12.0)),
        moved.guns());
  }
}
