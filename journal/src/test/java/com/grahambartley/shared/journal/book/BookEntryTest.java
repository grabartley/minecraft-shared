package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
        new BookEntry(ID, PEOPLE, Optional.empty(), false),
        read("{\"category\": \"journal_test:people\"}"));
  }

  @Test
  @DisplayName("an entry names the advancement it waits for and whether it hides until then")
  void hidden() {
    assertEquals(
        new BookEntry(
            ID, PEOPLE, Optional.of(Identifier.of("journal_test", "met_the_fence")), true),
        read(
            """
            {"category": "journal_test:people", "advancement": "journal_test:met_the_fence",
             "secret": true}
            """));
  }
}
