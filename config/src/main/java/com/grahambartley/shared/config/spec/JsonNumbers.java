package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import java.math.BigDecimal;
import java.util.Optional;

public final class JsonNumbers {

  private JsonNumbers() {}

  public static Optional<BigDecimal> read(final JsonElement json) {
    if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) {
      return Optional.empty();
    }
    try {
      return Optional.of(json.getAsBigDecimal());
    } catch (NumberFormatException error) {
      return Optional.empty();
    }
  }
}
