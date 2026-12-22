package com.grahambartley.shared.guns.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.Guns;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GunActionPayloadTest {

  @ParameterizedTest
  @EnumSource(GunActionPayload.Action.class)
  @DisplayName("an inspect or bash press arrives as the same action")
  void roundTrip(final GunActionPayload.Action action) {
    final ByteBuf buf = Unpooled.buffer();
    GunActionPayload.CODEC.encode(buf, new GunActionPayload(action));
    assertEquals(new GunActionPayload(action), GunActionPayload.CODEC.decode(buf));
    assertEquals(Guns.id("action"), new GunActionPayload(action).getId().id());
  }
}
