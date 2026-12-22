package com.grahambartley.shared.gore.spray;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.Spray;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SprayPayloadTest {

  static Stream<Arguments> payloads() {
    return Stream.of(
        Arguments.of(0, Spray.SHOT, 0.0F, 0.5F, false),
        Arguments.of(42, Spray.SEVER, -90.0F, Float.NaN, true),
        Arguments.of(Integer.MAX_VALUE, Spray.SCATTER, 179.5F, 1.0F, false),
        Arguments.of(7, new Spray(32, 0.6, 0.24, 0.1, true, 1), Float.NaN, 0.5F, false),
        Arguments.of(9, Spray.NONE, 30.0F, 0.85F, true));
  }

  @ParameterizedTest(name = "entity {0}, {1}, yaw {2}, entry {3}, sever {4}")
  @MethodSource("payloads")
  @DisplayName(
      "the victim, the spray, its direction, the entry height and whether it is a cut cross the network unchanged")
  void roundTrips(
      final int entityId,
      final Spray spray,
      final float yaw,
      final float entry,
      final boolean sever) {
    final ByteBuf buf = Unpooled.buffer();
    SprayPayload.CODEC.encode(buf, new SprayPayload(entityId, spray, yaw, entry, sever));
    assertEquals(
        new SprayPayload(entityId, spray, yaw, entry, sever), SprayPayload.CODEC.decode(buf));
  }

  @ParameterizedTest(name = "entity {0}")
  @MethodSource("payloads")
  @DisplayName("the payload is known by the module's own id")
  void id(final int entityId, final Spray spray) {
    assertEquals(
        "gb_gore:spray",
        new SprayPayload(entityId, spray, 0.0F, 0.0F, false).getId().id().toString());
  }
}
