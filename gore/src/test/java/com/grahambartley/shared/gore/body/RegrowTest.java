package com.grahambartley.shared.gore.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.stream.Stream;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class RegrowTest {

  static Stream<Regrow> regrows() {
    return Stream.of(new Regrow(24_000, 24_000), new Regrow(0, 1), new Regrow(1_234, 24_000));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("regrows")
  @DisplayName("a regrow timer is saved and read back unchanged")
  void saved(final Regrow regrow) {
    assertEquals(
        regrow,
        Regrow.CODEC
            .parse(
                JsonOps.INSTANCE, Regrow.CODEC.encodeStart(JsonOps.INSTANCE, regrow).getOrThrow())
            .getOrThrow());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("regrows")
  @DisplayName("a regrow timer crosses the network unchanged")
  void synced(final Regrow regrow) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    Regrow.PACKET_CODEC.encode(buf, regrow);
    assertEquals(regrow, Regrow.PACKET_CODEC.decode(buf));
  }

  @ParameterizedTest(name = "left {0} of {1}: {2} of {3}")
  @CsvSource({"25, 24, 24, 24", "1, 0, 1, 1", "-3, 10, 0, 10", "5, -2, 1, 1", "7, 10, 7, 10"})
  @DisplayName("a timer never has more left than its total, less than none, or a total under one")
  void clamped(final int left, final int total, final int keptLeft, final int keptTotal) {
    assertEquals(keptLeft, new Regrow(left, total).left());
    assertEquals(keptTotal, new Regrow(left, total).total());
  }
}
