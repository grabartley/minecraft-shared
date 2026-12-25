package com.grahambartley.shared.config.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EnglishFallbackTest {

  private static final Map<String, String> ENGLISH =
      Map.of("mod.changed", "Set %s to %s", "mod.radius", "Radius");

  private static Stream<Arguments> texts() {
    return Stream.of(
        Arguments.of(
            "a line inside another",
            Text.translatable("mod.changed", Text.translatable("mod.radius"), 32),
            Text.translatableWithFallback(
                "mod.changed",
                "Set %s to %s",
                Text.translatableWithFallback("mod.radius", "Radius"),
                32)),
        Arguments.of(
            "a line that follows plain text, with its colours",
            Text.literal("- ")
                .append(Text.translatable("mod.radius").formatted(Formatting.RED))
                .formatted(Formatting.GRAY),
            Text.literal("- ")
                .append(
                    Text.translatableWithFallback("mod.radius", "Radius").formatted(Formatting.RED))
                .formatted(Formatting.GRAY)),
        Arguments.of(
            "a line with its own fallback",
            Text.translatableWithFallback("mod.radius", "Reach"),
            Text.translatableWithFallback("mod.radius", "Reach")),
        Arguments.of(
            "a line no mod has",
            Text.translatable("block.minecraft.stone"),
            Text.translatable("block.minecraft.stone")));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("texts")
  @DisplayName("every line that a mod's lang file has carries its English")
  void linesCarryTheirEnglish(final String name, final Text sent, final Text expected) {
    final EnglishLines english = mock(EnglishLines.class);
    when(english.line(anyString()))
        .thenAnswer(call -> Optional.ofNullable(ENGLISH.get(call.<String>getArgument(0))));

    assertEquals(expected, new EnglishFallback(english).fill(sent));
  }
}
