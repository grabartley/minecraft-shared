package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.TestBodies;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CrawlRulesTest {

  @ParameterizedTest(name = "lost {0}, aloft {1}: legless {2}, crawls {3}")
  @CsvSource({
    "'', false, false, false",
    "RIGHT_LEG, false, false, false",
    "RIGHT_LEG LEFT_LEG, false, true, true",
    "RIGHT_LEG LEFT_LEG, true, true, false",
    "RIGHT_LEG LEFT_LEG*, false, false, false",
    "RIGHT_LEG LEFT_LEG RIGHT_ARM LEFT_ARM, false, true, true"
  })
  @DisplayName("a body with both legs gone crawls unless it flies, and a replaced leg stands it up")
  void crawls(final String lost, final boolean aloft, final boolean legless, final boolean crawls) {
    assertEquals(legless, CrawlRules.legless(TestBodies.lost(lost)));
    assertEquals(crawls, CrawlRules.crawls(TestBodies.lost(lost), aloft));
  }

  @ParameterizedTest(name = "crawls {0}, alive {1}, sleeping {2}, riding {3}: low {4}")
  @CsvSource({
    "true, true, false, false, true",
    "true, false, false, false, false",
    "true, true, true, false, false",
    "true, true, false, true, false",
    "false, true, false, false, false"
  })
  @DisplayName("a crawling body is held low except while it dies, sleeps or rides")
  void holdsLow(
      final boolean crawls,
      final boolean alive,
      final boolean sleeping,
      final boolean riding,
      final boolean low) {
    assertEquals(low, CrawlRules.holdsLow(crawls, alive, sleeping, riding));
  }

  @ParameterizedTest(name = "low {0}, now {1}: settles {2}")
  @CsvSource({
    "true, STANDING, true",
    "false, SWIMMING, true",
    "false, STANDING, false",
    "false, SLEEPING, false"
  })
  @DisplayName("only a body held low or still lying low needs its pose settled")
  void settles(final boolean low, final EntityPose current, final boolean settles) {
    assertEquals(settles, CrawlRules.settles(low, current));
  }

  @ParameterizedTest(name = "{0}, player {1}: low shape {2}")
  @CsvSource({
    "SWIMMING, false, true",
    "SWIMMING, true, false",
    "STANDING, false, false",
    "CROUCHING, false, false"
  })
  @DisplayName("a mob lying low takes the low shape, and a player keeps vanilla's")
  void lowShape(final EntityPose pose, final boolean player, final boolean low) {
    assertEquals(low, CrawlRules.lowShape(pose, player));
  }

  @ParameterizedTest(name = "low {0}, now {1}, room {2}: {3}")
  @CsvSource({
    "true, STANDING, true, SWIMMING",
    "true, SWIMMING, false, SWIMMING",
    "false, SWIMMING, true, STANDING",
    "false, SWIMMING, false, SWIMMING",
    "false, STANDING, false, STANDING",
    "false, SLEEPING, true, SLEEPING"
  })
  @DisplayName("a body goes low at once and stands again only where there is room")
  void pose(
      final boolean low, final EntityPose current, final boolean room, final EntityPose next) {
    assertEquals(next, CrawlRules.pose(low, current, room));
  }

  @ParameterizedTest(name = "{0} x {1} at scale {2}: {3} tall, eyes at {4}")
  @CsvSource({
    "0.6, 1.95, 1.0, 0.6, 0.4",
    "0.6, 1.8, 1.0, 0.6, 0.4",
    "0.4, 0.5, 1.0, 0.5, 0.3333333",
    "0.3, 0.975, 0.5, 0.3, 0.2",
    "1.2, 3.9, 2.0, 1.2, 0.8"
  })
  @DisplayName(
      "a crawling body is no taller than a swimming player of its scale and keeps its width")
  void low(
      final float width,
      final float height,
      final float scale,
      final float lowHeight,
      final float eyes) {
    final EntityDimensions low = CrawlRules.low(EntityDimensions.changing(width, height), scale);
    assertEquals(width, low.width(), 1.0E-5F);
    assertEquals(lowHeight, low.height(), 1.0E-5F);
    assertEquals(eyes, low.eyeHeight(), 1.0E-5F);
  }

  @ParameterizedTest(name = "crawls {0}, living mount {1}: rides {2}")
  @CsvSource({"false, true, true", "true, true, false", "true, false, true", "false, false, true"})
  @DisplayName("a crawling body can ride a boat or a cart but not a horse")
  void mayRide(final boolean crawls, final boolean living, final boolean rides) {
    assertEquals(rides, CrawlRules.mayRide(crawls, living));
  }

  @ParameterizedTest(name = "crawls {0}, riding {1}: dies low {2}")
  @CsvSource({
    "true, false, true",
    "true, true, false",
    "false, false, false",
    "false, true, false"
  })
  @DisplayName("a crawling body dies lying low unless it sits on a mount or in a seat")
  void diesLow(final boolean crawls, final boolean riding, final boolean low) {
    assertEquals(low, CrawlRules.diesLow(crawls, riding));
  }
}
