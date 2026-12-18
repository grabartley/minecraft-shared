package com.grahambartley.shared.gore.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.bleed.BleedRules;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class BodyStateTest {

  private static final LostPart FITTED =
      new LostPart(LimbCondition.REPLACED, 5L, 0, Optional.empty());

  static Stream<BodyState> bodies() {
    return Stream.of(
        BodyState.WHOLE,
        BodyState.WHOLE.cut(BodyPart.LEFT_ARM, 100L, 0),
        new BodyState(
            Map.of(BodyPart.RIGHT_LEG, FITTED, BodyPart.HEAD, LostPart.missing(3L, 0)), 3L));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("bodies")
  @DisplayName("a body is saved and read back unchanged")
  void saved(final BodyState body) {
    assertEquals(
        body,
        BodyState.CODEC
            .parse(
                JsonOps.INSTANCE, BodyState.CODEC.encodeStart(JsonOps.INSTANCE, body).getOrThrow())
            .getOrThrow());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("bodies")
  @DisplayName("a body crosses the network unchanged")
  void synced(final BodyState body) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    BodyState.PACKET_CODEC.encode(buf, body);
    assertEquals(body, BodyState.PACKET_CODEC.decode(buf));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("cutting a part marks only that part missing and stamps the time")
  void cut(final BodyPart part) {
    final BodyState body = BodyState.WHOLE.cut(part, 40L, 0);
    for (final BodyPart other : BodyPart.values()) {
      assertEquals(other == part, body.missing(other), other.asString());
    }
    assertEquals(40L, body.lastCutAt());
    assertFalse(body.whole());
  }

  @Test
  @DisplayName("a whole part is never stored, so a whole body stays empty")
  void wholeNotStored() {
    final BodyState body =
        new BodyState(
            Map.of(BodyPart.HEAD, new LostPart(LimbCondition.WHOLE, 1L, 0, Optional.empty())), 1L);
    assertTrue(body.whole());
    assertEquals(LimbCondition.WHOLE, body.condition(BodyPart.HEAD));
  }

  @ParameterizedTest(name = "cut at {0}, now {1}: recent {2}")
  @CsvSource({"100, 100, true", "100, 299, true", "100, 300, false", "0, 5000, false"})
  @DisplayName("a cut counts as recent for the cooldown and no longer")
  void cutRecently(final long cutAt, final long now, final boolean recent) {
    assertEquals(recent, BodyState.WHOLE.cut(BodyPart.LEFT_LEG, cutAt, 0).cutRecently(now, 200L));
  }

  @Test
  @DisplayName("a body that was never cut is never cut recently")
  void neverCut() {
    assertFalse(BodyState.WHOLE.cutRecently(0L, 200L));
  }

  @Test
  @DisplayName("death keeps replaced limbs and drops every missing part")
  void afterDeath() {
    final BodyState body =
        new BodyState(
            Map.of(BodyPart.RIGHT_LEG, FITTED, BodyPart.LEFT_ARM, LostPart.missing(3L, 0)), 3L);
    assertEquals(
        new BodyState(Map.of(BodyPart.RIGHT_LEG, FITTED), BodyState.NEVER), body.afterDeath());
    assertTrue(BodyState.WHOLE.cut(BodyPart.HEAD, 1L, 0).afterDeath().whole());
  }

  @ParameterizedTest(name = "now {0}: open {1}")
  @CsvSource({
    "99, ''",
    "100, 'left_arm right_leg'",
    "299, 'left_arm right_leg'",
    "300, 'right_leg'",
    "700, ''"
  })
  @DisplayName("open wounds are the missing parts still inside their bleed time")
  void openWounds(final long now, final String open) {
    final BodyState body = twoWounds();
    final List<BodyPart> expected =
        open.isBlank()
            ? List.of()
            : Arrays.stream(open.split(" "))
                .map(name -> BodyPart.named(name).orElseThrow())
                .toList();
    assertEquals(expected, body.openWounds(now));
    assertEquals(!expected.isEmpty(), body.bleeding(now));
  }

  @ParameterizedTest(name = "closed at {0}")
  @CsvSource({"100", "250", "299"})
  @DisplayName("closing every wound stops all bleeding and keeps the parts missing")
  void closeWounds(final long now) {
    final BodyState shut = twoWounds().closeWounds(now);
    assertFalse(shut.bleeding(now));
    assertTrue(shut.missing(BodyPart.LEFT_ARM));
    assertTrue(shut.missing(BodyPart.RIGHT_LEG));
    assertEquals(FITTED, shut.parts().get(BodyPart.HEAD));
    assertEquals(150L, shut.lastCutAt());
  }

  @Test
  @DisplayName("closing a body that is not bleeding returns it unchanged")
  void closeWoundsWhenDry() {
    final BodyState body = twoWounds();
    assertSame(body, body.closeWounds(800L));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("the newest cut is the part lost at the last cut")
  void newestCut(final BodyPart part) {
    final BodyState body = BodyState.WHOLE.cut(BodyPart.HEAD, 10L, 0).cut(part, 90L, 0);
    assertEquals(Optional.of(part), body.newestCut());
  }

  @Test
  @DisplayName("a whole body or one with only replaced limbs has no newest cut")
  void noNewestCut() {
    assertEquals(Optional.empty(), BodyState.WHOLE.newestCut());
    assertEquals(Optional.empty(), new BodyState(Map.of(BodyPart.HEAD, FITTED), 5L).newestCut());
  }

  @ParameterizedTest(name = "second cut at {0}")
  @CsvSource({"130", "260"})
  @DisplayName("a second cut moves the pulse clock for every open wound to that cut")
  void secondCutRestartsThePulse(final long second) {
    final BodyState body =
        BodyState.WHOLE.cut(BodyPart.LEFT_ARM, 100L, 1200).cut(BodyPart.RIGHT_LEG, second, 1200);
    assertEquals(second, body.lastCutAt());
    assertTrue(BleedRules.pulses(body.lastCutAt(), second + 60L, 3));
    assertFalse(BleedRules.pulses(body.lastCutAt(), 160L, 3), "the first cut's pulse is gone");
  }

  private static BodyState twoWounds() {
    return new BodyState(
        Map.of(
            BodyPart.LEFT_ARM,
            LostPart.missing(100L, 200),
            BodyPart.RIGHT_LEG,
            LostPart.missing(100L, 600),
            BodyPart.HEAD,
            FITTED),
        150L);
  }

  @ParameterizedTest(name = "cut {0}")
  @CsvSource({"''", "HEAD", "RIGHT_ARM LEFT_LEG", "HEAD RIGHT_ARM LEFT_ARM RIGHT_LEG LEFT_LEG"})
  @DisplayName("the missing parts are exactly the parts that were cut")
  void missingParts(final String cuts) {
    BodyState body = BodyState.WHOLE;
    final Set<BodyPart> expected = EnumSet.noneOf(BodyPart.class);
    for (final String name : cuts.isBlank() ? new String[0] : cuts.split(" ")) {
      body = body.cut(BodyPart.valueOf(name), 0L, 0);
      expected.add(BodyPart.valueOf(name));
    }
    assertEquals(expected, body.missingParts());
  }

  static BodyState lost(final String parts) {
    BodyState body = BodyState.WHOLE;
    if (!parts.isEmpty()) {
      for (final String name : parts.split(";")) {
        body = body.cut(BodyPart.valueOf(name), 0L, 0);
      }
    }
    return body;
  }

  @ParameterizedTest(name = "[{0}] lost: leg lost {1}, limbs lost {2}")
  @CsvSource({
    "'', false, 0",
    "HEAD, false, 0",
    "RIGHT_LEG, true, 1",
    "LEFT_LEG, true, 1",
    "RIGHT_ARM;LEFT_ARM, false, 2",
    "RIGHT_ARM;LEFT_LEG;HEAD, true, 2",
    "RIGHT_ARM;LEFT_ARM;RIGHT_LEG;LEFT_LEG, true, 4"
  })
  @DisplayName("a body tells whether a leg is gone and how many limbs it has lost, head aside")
  void legsAndLimbs(final String parts, final boolean legLost, final int limbsLost) {
    final BodyState body = lost(parts);
    assertEquals(legLost, body.legLost());
    assertEquals(limbsLost, body.limbsLost());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName(
      "fitting a replacement to a lost limb marks it replaced, not missing, and keeps the cut time")
  void fit(final BodyPart part) {
    final BodyState body = BodyState.WHOLE.cut(part, 40L, 100).fit(part, 300L);
    assertTrue(body.replaced(part));
    assertFalse(body.missing(part));
    assertEquals(Set.of(part), body.replacedParts());
    assertTrue(body.missingParts().isEmpty());
    assertEquals(40L, body.lastCutAt());
    assertFalse(body.bleeding(300L));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("taking a replacement off leaves the limb missing again with no fresh wound")
  void takeOff(final BodyPart part) {
    final BodyState body = BodyState.WHOLE.fit(part, 10L).takeOff(part, 500L);
    assertTrue(body.missing(part));
    assertFalse(body.replaced(part));
    assertFalse(body.bleeding(500L));
    assertTrue(body.afterDeath().whole());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("healing a part makes it whole and leaves the others as they were")
  void heal(final BodyPart part) {
    BodyState body = BodyState.WHOLE;
    for (final BodyPart each : BodyPart.values()) {
      body = body.cut(each, 5L, 0);
    }
    final BodyState healed = body.heal(part);
    for (final BodyPart other : BodyPart.values()) {
      assertEquals(other != part, healed.missing(other), other.asString());
    }
    assertTrue(BodyState.WHOLE.cut(part, 1L, 0).heal(part).whole());
  }

  @ParameterizedTest(name = "opened {0} for {1}, at {2}: bleeding {3}")
  @CsvSource({
    "100, 240, 100, true",
    "100, 240, 339, true",
    "100, 240, 340, false",
    "100, 240, 99, false"
  })
  @DisplayName("a gash bleeds for its time without any limb lost")
  void gashBleeds(final long opened, final int ticks, final long now, final boolean bleeding) {
    final BodyState body = BodyState.WHOLE.gash(opened, ticks);
    assertEquals(bleeding, body.bleeding(now));
    assertEquals(bleeding, body.gashed(now));
    assertTrue(body.missingParts().isEmpty());
    assertTrue(body.whole());
  }

  @ParameterizedTest(name = "cut at {0}, gashed at {1}: pulses from {2}")
  @CsvSource({"50, 100, 100", "200, 100, 200"})
  @DisplayName("pulses run from the newest wound, cut or gash")
  void pulsesFromTheNewest(final long cut, final long gashed, final long from) {
    assertEquals(
        from, BodyState.WHOLE.cut(BodyPart.LEFT_ARM, cut, 400).gash(gashed, 240).pulseFrom());
  }

  @ParameterizedTest(name = "gash at {0}, again at {1}: still bleeding at {2} is {3}")
  @CsvSource({"100, 200, 400, true", "100, 200, 440, false"})
  @DisplayName("a new gash refreshes the time and does not stack")
  void gashRefreshes(final long first, final long second, final long now, final boolean bleeding) {
    assertEquals(bleeding, BodyState.WHOLE.gash(first, 240).gash(second, 240).bleeding(now));
  }

  @ParameterizedTest(name = "closed at {0}")
  @CsvSource({"150", "300"})
  @DisplayName("closing wounds, or the gash alone, stops a gash and keeps the limbs")
  void closingAGash(final long now) {
    final BodyState body = BodyState.WHOLE.cut(BodyPart.RIGHT_LEG, 100L, 1000).gash(100L, 240);
    assertFalse(body.closeWounds(now).bleeding(now));
    assertFalse(body.closeGash(now).gashed(now));
    assertTrue(body.closeGash(now).bleeding(now));
    assertTrue(body.closeWounds(now).missing(BodyPart.RIGHT_LEG));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("cutting, regrowing and healing a limb keep an open gash")
  void limbsKeepTheGash(final BodyPart part) {
    final BodyState body = BodyState.WHOLE.gash(100L, 240).cut(part, 110L, 0);
    assertTrue(body.gashed(120L));
    assertTrue(body.heal(part).gashed(120L));
    assertTrue(body.withParts(java.util.Map.of()).gashed(120L));
    assertFalse(body.afterDeath().gashed(120L));
  }
}
