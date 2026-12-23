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

class BookEntryTest {

  private static final Identifier ID = Identifier.of("journal_test", "people/fence");
  private static final Identifier PEOPLE = Identifier.of("journal_test", "people");

  private static BookEntry read(final String json) {
    return BookEntry.read(ID, JsonParser.parseString(json).getAsJsonObject());
  }

  @Test
  @DisplayName("an entry with no advancement is always open")
  void open() {
    assertEquals(
        new BookEntry(ID, PEOPLE, Optional.empty(), Optional.empty(), false),
        read(
            "{\"name\": \"a\", \"icon\": \"minecraft:map\", \"pages\": [], \"category\": \"journal_test:people\"}"));
  }

  @Test
  @DisplayName("an advancement that is not an id leaves the entry open, as Patchouli does")
  void brokenAdvancement() {
    final BookEntry entry =
        read(
            """
            {"name": "a", "icon": "minecraft:map", "pages": [],
             "category": "journal_test:people", "advancement": "journal_test:Met The Fence"}
            """);
    assertEquals(Optional.empty(), entry.advancement());
    assertEquals(Optional.of("journal_test:Met The Fence"), entry.brokenAdvancement());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{'name': 'a', 'icon': 'b', 'pages': []}",
        "{'name': 'a', 'icon': 'b', 'pages': [], 'category': 'people'}",
        "{'name': 'a', 'icon': 'b', 'category': 'journal_test:people'}",
        "{'name': 'a', 'pages': [], 'category': 'journal_test:people'}",
        "{'icon': 'b', 'pages': [], 'category': 'journal_test:people'}"
      })
  @DisplayName("an entry Patchouli could not load is refused")
  void refused(final String json) {
    assertThrows(JsonParseException.class, () -> read(json));
  }

  @Test
  @DisplayName("an entry names the advancement it waits for and whether it hides until then")
  void hidden() {
    assertEquals(
        new BookEntry(
            ID,
            PEOPLE,
            Optional.of(Identifier.of("journal_test", "met_the_fence")),
            Optional.empty(),
            true),
        read(
            """
            {"name": "a", "icon": "minecraft:map", "pages": [],
             "category": "journal_test:people", "advancement": "journal_test:met_the_fence",
             "secret": true}
            """));
  }
}
