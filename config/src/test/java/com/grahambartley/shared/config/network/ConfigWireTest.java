package com.grahambartley.shared.config.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigWireTest {

  private static WireBatch everyKind() {
    final Map<String, WireValue> values = new LinkedHashMap<>();
    values.put("a.flag", new WireValue.Flag(true));
    values.put("a.whole", new WireValue.Whole(-7));
    values.put("a.fraction", new WireValue.Fraction(0.25));
    values.put("a.word", new WireValue.Word("everyone"));
    values.put("a.ids", new WireValue.Ids(List.of(Identifier.ofVanilla("torch"))));
    values.put(
        "a.flags",
        new WireValue.Flags(
            Map.of(Identifier.ofVanilla("chest"), true, Identifier.ofVanilla("barrel"), false)));
    return new WireBatch("test_mod", 12, true, values);
  }

  private static PacketByteBuf header(final int count) {
    final PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
    buf.writeString("test_mod");
    buf.writeVarInt(1);
    buf.writeBoolean(false);
    buf.writeVarInt(count);
    return buf;
  }

  private static byte[] bytes(final PacketByteBuf buf) {
    final byte[] bytes = new byte[buf.readableBytes()];
    buf.readBytes(bytes);
    return bytes;
  }

  @Test
  @DisplayName("every kind of value goes over the wire and back")
  void roundTrip() {
    assertEquals(Optional.of(everyKind()), ConfigWire.decode(ConfigWire.encode(everyKind())));
  }

  @Test
  @DisplayName("truncated bytes, trailing bytes and an unknown tag are refused")
  void malformed() {
    final byte[] body = ConfigWire.encode(everyKind());
    assertEquals(Optional.empty(), ConfigWire.decode(Arrays.copyOf(body, body.length - 1)));
    assertEquals(Optional.empty(), ConfigWire.decode(Arrays.copyOf(body, body.length + 1)));
    final PacketByteBuf unknownTag = header(1);
    unknownTag.writeString("a.x");
    unknownTag.writeByte(9);
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(unknownTag)));
    assertEquals(Optional.empty(), ConfigWire.decode(new byte[0]));
  }

  @ParameterizedTest(name = "tag {0}")
  @ValueSource(ints = {4, 5})
  @DisplayName("sizes over the caps are refused before anything is read")
  void caps(final int tag) {
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(header(ConfigWire.MAX_SETTINGS + 1))));
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(header(-1))));
    final PacketByteBuf ids = header(1);
    ids.writeString("a.ids");
    ids.writeByte(tag);
    ids.writeVarInt(ConfigWire.MAX_IDS + 1);
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(ids)));
  }

  @Test
  @DisplayName("a setting named twice or an invalid id is refused")
  void duplicatesAndBadIds() {
    final PacketByteBuf twice = header(2);
    for (int copy = 0; copy < 2; copy++) {
      twice.writeString("a.flag");
      twice.writeByte(0);
      twice.writeBoolean(true);
    }
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(twice)));
    final PacketByteBuf badId = header(1);
    badId.writeString("a.ids");
    badId.writeByte(4);
    badId.writeVarInt(1);
    badId.writeString("Not Valid");
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(badId)));
  }

  @Test
  @DisplayName("a non-finite number decodes so the server can refuse it with a reason")
  void nonFiniteDecodes() {
    final WireBatch batch =
        new WireBatch("m", 1, false, Map.of("a.x", new WireValue.Fraction(Double.NaN)));
    assertTrue(ConfigWire.decode(ConfigWire.encode(batch)).isPresent());
  }

  @Test
  @DisplayName("an id flagged twice is refused")
  void idFlaggedTwice() {
    final PacketByteBuf twice = header(1);
    twice.writeString("a.flags");
    twice.writeByte(5);
    twice.writeVarInt(2);
    for (int copy = 0; copy < 2; copy++) {
      twice.writeString("minecraft:chest");
      twice.writeBoolean(true);
    }
    assertEquals(Optional.empty(), ConfigWire.decode(bytes(twice)));
  }

  @Test
  @DisplayName("a word of the longest length goes over the wire and back")
  void longestWord() {
    final WireBatch batch =
        new WireBatch(
            "test_mod",
            1,
            false,
            Map.of("a.word", new WireValue.Word("ж".repeat(ConfigWire.MAX_WORD))));
    assertEquals(Optional.of(batch), ConfigWire.decode(ConfigWire.encode(batch)));
  }
}
