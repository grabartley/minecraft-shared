package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.List;
import net.minecraft.util.Identifier;
import net.minecraft.util.InvalidIdentifierException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BookJsonTest {

  private static JsonObject with(final String value) {
    final JsonObject json = new JsonObject();
    json.addProperty("category", value);
    return json;
  }

  @Test
  @DisplayName("an id is read when it names its namespace")
  void fullId() {
    assertEquals(
        Identifier.of("journal_test", "gear"),
        BookJson.fullId(with("journal_test:gear"), "category"));
  }

  @Test
  @DisplayName("an id that is missing, has no namespace or is not one is refused")
  void badId() {
    assertThrows(JsonParseException.class, () -> BookJson.fullId(new JsonObject(), "category"));
    assertThrows(JsonParseException.class, () -> BookJson.fullId(with("gear"), "category"));
    assertThrows(
        InvalidIdentifierException.class,
        () -> BookJson.fullId(with("journal_test:Big Gear"), "category"));
  }

  @Test
  @DisplayName("every key asked for has to be there")
  void needsText() {
    final JsonObject json = with("a");
    assertDoesNotThrow(() -> BookJson.needsText(json, List.of("category")));
    assertThrows(
        JsonParseException.class, () -> BookJson.needsText(json, List.of("category", "name")));
  }
}
