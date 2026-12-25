package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class JsonNumbersTest {

  @ParameterizedTest
  @CsvSource({
    "40, 40, 0",
    "-40.50, -4050, 2",
    "1e40, 1, -40",
    "1e2147483647, 1, -2147483647",
    "1e-2147483647, 1, 2147483647"
  })
  @DisplayName("a JSON number is read exactly as written")
  void reads(final String json, final long digits, final int scale) {
    assertEquals(
        Optional.of(BigDecimal.valueOf(digits, scale)),
        JsonNumbers.read(JsonParser.parseString(json)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1e2147483649", "1e-2147483648", "\"40\"", "true", "null", "[]", "{}"})
  @DisplayName("an unreadable number and any other JSON read as nothing")
  void refuses(final String json) {
    assertEquals(Optional.empty(), JsonNumbers.read(JsonParser.parseString(json)));
  }
}
