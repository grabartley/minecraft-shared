package com.grahambartley.shared.gore.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.util.TriState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GoreEventsTest {

  private static final List<String> HEARD = new ArrayList<>();
  private static boolean listening;
  private static boolean staggered;
  private static boolean mayLosePart;
  private static boolean crawls;

  @BeforeAll
  static void listen() {
    GoreEvents.STAGGERED.register(entity -> false);
    GoreEvents.STAGGERED.register(entity -> listening && staggered);
    GoreEvents.MAY_LOSE_PART.register(entity -> !listening || mayLosePart);
    GoreEvents.MAY_LOSE_PART.register(entity -> true);
    GoreEvents.CRAWLS.register(entity -> listening && crawls);
    GoreEvents.CRAWLS.register(entity -> false);
    GoreEvents.BLOW.register(
        (victim, source, blow) -> listening ? new Blow(true, blow.barred(), blow.shot()) : blow);
    GoreEvents.BLOW.register(
        (victim, source, blow) -> listening ? new Blow(blow.severing(), true, blow.shot()) : blow);
    GoreEvents.BLEEDS.register(entity -> TriState.DEFAULT);
    GoreEvents.BLEEDS.register(entity -> listening ? TriState.FALSE : TriState.DEFAULT);
    GoreEvents.BLEEDS.register(entity -> listening ? TriState.TRUE : TriState.DEFAULT);
    GoreEvents.BLEED_TICKS.register((entity, ticks) -> listening ? ticks / 3 : ticks);
    GoreEvents.BLEED_TICKS.register((entity, ticks) -> listening ? ticks + 1 : ticks);
    GoreEvents.CUT.register(severed -> heard("first " + severed.part()));
    GoreEvents.CUT.register(severed -> heard("second " + severed.replaced()));
    GoreEvents.SPRAY.register(
        (victim, source, spray) -> listening ? Optional.of(Spray.SCATTER) : spray);
    GoreEvents.SPRAY.register(
        (victim, source, spray) ->
            listening ? spray.map(found -> found == Spray.SCATTER ? Spray.SEVER : found) : spray);
  }

  private static void heard(final String line) {
    if (listening) {
      HEARD.add(line);
    }
  }

  @BeforeEach
  void start() {
    HEARD.clear();
    listening = true;
    staggered = false;
    mayLosePart = true;
    crawls = false;
  }

  @AfterEach
  void stop() {
    listening = false;
  }

  @Test
  @DisplayName("a body is staggered when any listener says so")
  void staggered() {
    assertFalse(GoreEvents.STAGGERED.invoker().test(null));
    staggered = true;
    assertTrue(GoreEvents.STAGGERED.invoker().test(null));
  }

  @Test
  @DisplayName("a body crawls when any listener says so")
  void crawls() {
    assertFalse(GoreEvents.CRAWLS.invoker().test(null));
    crawls = true;
    assertTrue(GoreEvents.CRAWLS.invoker().test(null));
  }

  @Test
  @DisplayName("a body may lose a part only when every listener agrees")
  void mayLosePart() {
    assertTrue(GoreEvents.MAY_LOSE_PART.invoker().test(null));
    mayLosePart = false;
    assertFalse(GoreEvents.MAY_LOSE_PART.invoker().test(null));
  }

  @Test
  @DisplayName("blow listeners each change the blow the one before them passed on")
  void blow() {
    assertEquals(
        new Blow(true, true, true),
        GoreEvents.BLOW.invoker().read(null, null, new Blow(false, false, true)));
  }

  @Test
  @DisplayName("the first listener with an answer decides whether a body bleeds")
  void bleeds() {
    assertEquals(TriState.FALSE, GoreEvents.BLEEDS.invoker().bleeds(null));
  }

  @Test
  @DisplayName("bleed time listeners each change the time the one before them passed on")
  void bleedTicks() {
    assertEquals(401, GoreEvents.BLEED_TICKS.invoker().ticks(null, 1200));
  }

  @Test
  @DisplayName("every cut listener hears each cut in the order they registered")
  void cut() {
    GoreEvents.CUT
        .invoker()
        .cut(
            new GoreEvents.Severed(
                null, BodyPart.LEFT_ARM, BodyState.WHOLE, BodyState.WHOLE, false));
    assertEquals(List.of("first LEFT_ARM", "second false"), HEARD);
  }

  @Test
  @DisplayName("spray listeners each change the spray the one before them passed on")
  void spray() {
    assertEquals(
        Optional.of(Spray.SEVER), GoreEvents.SPRAY.invoker().spray(null, null, Optional.empty()));
  }
}
