package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JsonNumbersTest {

  @ParameterizedTest
  @ValueSource(strings = {"40", "-40.50", "1e40", "1e2147483647", "1e-2147483647"})
  @DisplayName("a JSON number is read exactly as written")
  void reads(final String json) {
    assertEquals(Optional.of(new BigDecimal(json)), JsonNumbers.read(JsonParser.parseString(json)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1e2147483649", "1e-2147483648", "\"40\"", "true", "null", "[]", "{}"})
  @DisplayName("an unreadable number and any other JSON read as nothing")
  void refuses(final String json) {
    assertEquals(Optional.empty(), JsonNumbers.read(JsonParser.parseString(json)));
  }
}
