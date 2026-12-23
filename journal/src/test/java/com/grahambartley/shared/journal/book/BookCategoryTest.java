package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BookCategoryTest {

  private static final Identifier ID = Identifier.of("journal_test", "tools");

  private static BookCategory read(final String json) {
    return BookCategory.read(ID, JsonParser.parseString(json).getAsJsonObject());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{'name': 'a', 'description': 'b', 'icon': 'c'}",
        "{'name': 'a', 'description': 'b', 'icon': 'c', 'parent': ''}"
      })
  @DisplayName("a category with no parent, or an empty one, is at the top of the book")
  void top(final String json) {
    assertEquals(new BookCategory(ID, Optional.empty(), false), read(json));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{'description': 'b', 'icon': 'c'}",
        "{'name': 'a', 'icon': 'c'}",
        "{'name': 'a', 'description': 'b'}",
        "{'name': 'a', 'description': 'b', 'icon': 'c', 'parent': 'gear'}"
      })
  @DisplayName("a category Patchouli could not load is refused")
  void refused(final String json) {
    assertThrows(JsonParseException.class, () -> read(json));
  }

  @Test
  @DisplayName("a category can sit in another and hide while it has nothing to show")
  void child() {
    assertEquals(
        new BookCategory(ID, Optional.of(Identifier.of("journal_test", "gear")), true),
        read(
            """
            {"name": "a", "description": "b", "icon": "minecraft:map",
             "parent": "journal_test:gear", "secret": true}
            """));
  }
}
