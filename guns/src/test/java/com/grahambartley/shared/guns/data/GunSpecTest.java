package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.api.Feed;
import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.api.Hands;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class GunSpecTest {

  private static DataResult<GunSpec> parse(final String json) {
    return GunSpec.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
  }

  @Test
  @DisplayName("a gun file reads every field")
  void reads() {
    final String json =
        """
        {
          "hands": "two",
          "action": "automatic",
          "trigger_controls": "press",
          "feed": "magazine",
          "ammo": "#c:ammunition",
          "water": "jam",
          "failure": "jam",
          "reload_steps": [
            {"name": "drop"},
            {"name": "insert", "action": "swap_magazine"},
            {"name": "rack", "action": "chamber", "only_when_chamber_empty": true}
          ],
          "sounds": {"shot": "test:shot"},
          "stats": {"damage": 4, "fire_interval": 2, "capacity": 30},
          "crowded": {"cone": {"multiply": 2}},
          "mod_slots": {"muzzle": ["test:suppressor", "#test:muzzles"]},
          "repair": "minecraft:iron_ingot"
        }
        """;
    final GunSpec spec = parse(json).getOrThrow();
    assertEquals(Hands.TWO, spec.hands());
    assertTrue(spec.twoHanded());
    assertEquals(FireAction.AUTOMATIC, spec.action());
    assertEquals(TriggerControls.PRESS, spec.controls());
    assertEquals(Feed.MAGAZINE, spec.feed());
    assertTrue(spec.cycles());
    assertEquals(new ItemMatch(Identifier.of("c", "ammunition"), true), spec.ammo());
    assertEquals(Optional.empty(), spec.charge());
    assertEquals(WaterRule.JAM, spec.water());
    assertEquals(FailureKind.JAM, spec.failure());
    assertEquals(
        List.of("drop", "insert", "rack"), spec.steps().stream().map(ReloadStep::name).toList());
    assertEquals(Optional.of(Identifier.of("test", "shot")), spec.sounds().shot());
    assertEquals(4.0, spec.stats().get(GunStat.DAMAGE));
    assertEquals(30, spec.stats().integer(GunStat.CAPACITY));
    assertEquals(StatChanges.of(GunStat.CONE, StatChange.multiply(2)), spec.crowded());
    assertEquals(
        Map.of(
            "muzzle",
            List.of(
                ItemMatch.item(Identifier.of("test", "suppressor")),
                new ItemMatch(Identifier.of("test", "muzzles"), true))),
        spec.modSlots());
    assertEquals(Optional.of(ItemMatch.item(Identifier.ofVanilla("iron_ingot"))), spec.repair());
  }

  @Test
  @DisplayName("a gun file leaves out what it does not need")
  void defaults() {
    final GunSpec spec =
        parse(
                """
                {"feed": "muzzle", "ammo": "minecraft:iron_nugget",
                 "reload_steps": [{"name": "seat", "action": "seat_round"}]}
                """)
            .getOrThrow();
    assertEquals(Hands.ONE, spec.hands());
    assertFalse(spec.twoHanded());
    assertEquals(FireAction.SEMI, spec.action());
    assertEquals(TriggerControls.HOLD, spec.controls());
    assertFalse(spec.cycles());
    assertEquals(WaterRule.NONE, spec.water());
    assertEquals(FailureKind.MISFIRE, spec.failure());
    assertEquals(GunSounds.NONE, spec.sounds());
    assertEquals(GunStats.DEFAULTS, spec.stats());
    assertEquals(StatChanges.NONE, spec.crowded());
    assertEquals(Map.of(), spec.modSlots());
    assertEquals(Optional.empty(), spec.repair());
    assertEquals(GunLooks.DEFAULTS, spec.looks());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      value = {
        "no steps | {\"feed\": \"muzzle\", \"ammo\": \"a:b\", \"reload_steps\": []}",
        "magazine with no capacity | {\"feed\": \"magazine\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"swap_magazine\"}]}",
        "magazine with no swap | {\"feed\": \"magazine\", \"ammo\": \"a:b\","
            + " \"stats\": {\"capacity\": 12},"
            + " \"reload_steps\": [{\"name\": \"x\"}]}",
        "muzzle with no seat | {\"feed\": \"muzzle\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\"}]}",
        "tube with no insert | {\"feed\": \"by_hand\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"chamber\"}]}",
        "spent before true | {\"feed\": \"muzzle\", \"ammo\": \"a:b\","
            + " \"stats\": {\"true_range\": 40, \"spent_range\": 30},"
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"seat_round\"}]}",
        "no feed | {\"ammo\": \"a:b\", \"reload_steps\": [{\"name\": \"x\"}]}",
        "unknown feed | {\"feed\": \"belt\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"seat_round\"}]}",
        "unknown hands | {\"feed\": \"muzzle\", \"hands\": \"three\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"seat_round\"}]}",
        "unknown failure | {\"feed\": \"muzzle\", \"failure\": \"burst\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"seat_round\"}]}",
        "unknown action | {\"feed\": \"muzzle\", \"action\": \"lever\", \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"seat_round\"}]}",
        "unknown trigger controls | {\"feed\": \"muzzle\", \"trigger_controls\": \"tap\","
            + " \"ammo\": \"a:b\","
            + " \"reload_steps\": [{\"name\": \"x\", \"action\": \"seat_round\"}]}"
      })
  @DisplayName("a gun that could never load or fire is an error")
  void rejects(final String why, final String json) {
    assertTrue(parse(json).error().isPresent(), why);
  }

  @Test
  @DisplayName("a gun writes out and reads back the same")
  void roundTrip() {
    final GunSpec spec = TestGuns.servicePistol();
    assertEquals(
        spec,
        GunSpec.CODEC
            .parse(JsonOps.INSTANCE, GunSpec.CODEC.encodeStart(JsonOps.INSTANCE, spec).getOrThrow())
            .getOrThrow());
  }

  @Test
  @DisplayName("a gun file from before aiming moved to use still loads with its old fields")
  void oldFields() {
    final GunSpec spec =
        parse(
                """
                {"feed": "muzzle", "ammo": "minecraft:iron_nugget", "aims": true,
                 "reload_steps": [{"name": "seat", "action": "seat_round"}],
                 "stats": {"steady_spread": 1.5, "moving_spread": 5}}
                """)
            .getOrThrow();
    assertEquals(1.5, spec.stats().get(GunStat.AIMED_SPREAD));
    assertEquals(1.5, spec.stats().get(GunStat.HIP_SPREAD));
    assertEquals(5.0, spec.stats().get(GunStat.MOVING_SPREAD));
  }

  @Test
  @DisplayName("a gun file that still names magazine items loads without them")
  void oldMagazines() {
    final GunSpec spec =
        parse(
                """
                {"feed": "magazine", "ammo": "a:b", "magazines": "test:magazine",
                 "reload_steps": [{"name": "insert", "action": "swap_magazine"}],
                 "stats": {"capacity": 12, "magazine_scale": 1.5}}
                """)
            .getOrThrow();
    assertEquals(new GunStats(Map.of(GunStat.CAPACITY, 12.0)), spec.stats());
  }

  @Test
  @DisplayName("a gun racks when one of its steps chambers a round")
  void racks() {
    assertTrue(TestGuns.servicePistol().racks());
    assertTrue(TestGuns.shotgun().racks());
    assertFalse(TestGuns.revolver().racks());
    assertFalse(TestGuns.wheellock().racks());
  }

  @Test
  @DisplayName("withStats swaps only the stats")
  void withStats() {
    final GunSpec spec = TestGuns.wheellock();
    final GunStats next = new GunStats(Map.of(GunStat.DAMAGE, 12.0));
    final GunSpec changed = spec.withStats(next);
    assertEquals(next, changed.stats());
    assertEquals(spec.steps(), changed.steps());
    assertEquals(spec.charge(), changed.charge());
  }

  @ParameterizedTest(name = "{0} hands, stats {1}: {2}")
  @CsvSource(
      delimiter = '|',
      value = {
        "one | {\"capacity\": 12} | 3",
        "two | {\"capacity\": 12} | 4",
        "one | {\"capacity\": 12, \"bash_damage\": 7} | 7",
        "two | {\"capacity\": 12, \"bash_damage\": 3} | 3"
      })
  @DisplayName("a two-handed gun bashes for 4 and any other for 3, unless its file says otherwise")
  void bashDamage(final String hands, final String stats, final double damage) {
    final String json =
        """
        {"hands": "%s", "action": "semi", "feed": "magazine", "ammo": "minecraft:arrow",
         "reload_steps": [{"name": "insert", "action": "swap_magazine"}], "stats": %s}
        """
            .formatted(hands, stats);
    assertEquals(damage, parse(json).getOrThrow().stats().get(GunStat.BASH_DAMAGE));
  }

  @Test
  @DisplayName("only a gun loaded by hand with no slide, pump or bolt keeps its spent casings")
  void keepsCasings() {
    assertTrue(TestGuns.revolver().keepsCasings());
    assertFalse(TestGuns.shotgun().keepsCasings());
    assertFalse(TestGuns.servicePistol().keepsCasings());
    assertFalse(TestGuns.wheellock().keepsCasings());
    assertFalse(worked(TestGuns.revolver(), FireAction.BOLT).keepsCasings());
  }

  @ParameterizedTest
  @EnumSource(FireAction.class)
  @DisplayName("a pump or bolt gun is racked by hand and no other is")
  void racksByHand(final FireAction action) {
    assertEquals(
        action == FireAction.PUMP || action == FireAction.BOLT,
        worked(TestGuns.servicePistol(), action).racksByHand());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "a magazine gun has one clip for the whole reload, MAGAZINE, INSERT_ROUND, false,, EMPTY_RELOAD,",
    "a round put in by hand, BY_HAND, INSERT_ROUND, false,, EMPTY_RELOAD, gb_guns:two_handed#load_round",
    "a step of a muzzle loader, MUZZLE, SEAT_ROUND, false,, EMPTY_RELOAD, gb_guns:two_handed#load_round",
    "a rack works the action, BY_HAND, CHAMBER, false,, EMPTY_RELOAD, gb_guns:two_handed#clear",
    "a step that names its clip, BY_HAND, INSERT_ROUND, true,, EMPTY_RELOAD, test:gun#step",
    "a gun that names a clip for a round, BY_HAND, INSERT_ROUND, false, LOAD_ROUND, EMPTY_RELOAD, test:gun#gun",
    "a gun that names its clear, BY_HAND, CHAMBER, false, CLEAR, EMPTY_RELOAD, test:gun#gun",
    "a partial reload the gun names, BY_HAND, INSERT_ROUND, false, PARTIAL_RELOAD, PARTIAL_RELOAD,",
    "an empty reload the gun names, BY_HAND, INSERT_ROUND, false, EMPTY_RELOAD, EMPTY_RELOAD,",
    "a partial reload beside a named empty one, BY_HAND, INSERT_ROUND, false, EMPTY_RELOAD, PARTIAL_RELOAD, gb_guns:two_handed#load_round",
    "an empty reload beside a named partial one, BY_HAND, INSERT_ROUND, false, PARTIAL_RELOAD, EMPTY_RELOAD, gb_guns:two_handed#load_round"
  })
  @DisplayName("the clip a reload step plays")
  void stepClip(
      final String why,
      final Feed feed,
      final StepAction action,
      final boolean stepNames,
      final GunClip gunNames,
      final GunClip reload,
      final String expected) {
    final GunSpec base = TestGuns.crowdable(Hands.TWO);
    final GunSpec spec =
        TestGuns.clipped(
            TestGuns.fedBy(base, feed),
            gunNames == null ? GunClips.NONE : new GunClips(Map.of(gunNames, own("gun"))));
    final ReloadStep step =
        new ReloadStep(
            "step",
            action,
            false,
            Optional.empty(),
            Optional.empty(),
            stepNames ? Optional.of(own("step")) : Optional.empty());
    assertEquals(Optional.ofNullable(expected), spec.clip(step, reload).map(Clip::toString));
  }

  @Test
  @DisplayName("loading the charge plays the clip a gun names for a round")
  void chargeClip() {
    final GunSpec spec =
        TestGuns.clipped(
            TestGuns.wheellock(), new GunClips(Map.of(GunClip.LOAD_ROUND, own("gun"))));
    assertEquals(
        Optional.of(own("gun")),
        spec.clip(ReloadStep.charge(Optional.empty()), GunClip.EMPTY_RELOAD));
  }

  private static Clip own(final String name) {
    return new Clip(Identifier.of("test", "gun"), name);
  }

  private static GunSpec worked(final GunSpec spec, final FireAction action) {
    return TestGuns.reshaped(spec, action, spec.water(), spec.modSlots());
  }
}
