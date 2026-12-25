package com.grahambartley.shared.gametest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReceivedPacketsTest {

  @Test
  @DisplayName("a plain text has no keys")
  void literal() {
    assertEquals(List.of(), ReceivedPackets.keys(List.of(Text.literal("hello"))));
  }

  @Test
  @DisplayName("a translated text gives its key")
  void translatable() {
    assertEquals(List.of("chat.a"), ReceivedPackets.keys(List.of(Text.translatable("chat.a"))));
  }

  @Test
  @DisplayName("keys inside arguments and siblings are found, in reading order")
  void nested() {
    Text text =
        Text.translatable("chat.outer", Text.translatable("chat.arg"), "plain")
            .append(Text.literal(" and ").append(Text.translatable("chat.sibling")));

    assertEquals(
        List.of("chat.outer", "chat.arg", "chat.sibling"), ReceivedPackets.keys(List.of(text)));
  }

  @Test
  @DisplayName("keys from several texts are kept in order, repeats included")
  void several() {
    assertEquals(
        List.of("chat.a", "chat.b", "chat.a"),
        ReceivedPackets.keys(
            List.of(
                Text.translatable("chat.a"),
                Text.translatable("chat.b"),
                Text.translatable("chat.a"))));
  }
}
