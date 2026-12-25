package com.grahambartley.shared.gore.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class SprayTest {

  static Stream<Spray> sprays() {
    return Stream.of(Spray.NONE, Spray.SEVER, Spray.SHOT, Spray.SCATTER);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("sprays")
  @DisplayName("a spray crosses the network unchanged")
  void synced(final Spray spray) {
    final ByteBuf buf = Unpooled.buffer();
    Spray.PACKET_CODEC.encode(buf, spray);
    assertEquals(spray, Spray.PACKET_CODEC.decode(buf));
  }

  @ParameterizedTest(name = "drops {0}, pools {1}: {2} and {3}")
  @CsvSource({"-4, -1, 0, 0", "0, 0, 0, 0", "12, 2, 12, 2"})
  @DisplayName("a spray never has fewer than no drops or pools")
  void neverNegative(final int drops, final int pools, final int keptDrops, final int keptPools) {
    final Spray spray = new Spray(drops, 0.5, 0.1, 0.1, false, pools);
    assertEquals(keptDrops, spray.drops());
    assertEquals(keptPools, spray.pools());
  }
}
