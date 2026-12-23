package com.grahambartley.shared.journal.given;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Set;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GivenJournalsTest {

  private static final Identifier NOTEBOOK = Identifier.of("journal_test", "notebook");
  private static final Identifier LEDGER = Identifier.of("journal_test", "ledger");
  private static final JsonElement SAVED =
      JsonParser.parseString("[\"journal_test:ledger\", \"journal_test:notebook\"]");

  @Test
  @DisplayName("giving one book leaves the others still to give")
  void with() {
    final GivenJournals given = GivenJournals.NONE.with(NOTEBOOK);
    assertTrue(given.has(NOTEBOOK));
    assertFalse(given.has(LEDGER));
    assertFalse(GivenJournals.NONE.has(NOTEBOOK));
  }

  @Test
  @DisplayName("giving the same book again changes nothing")
  void twice() {
    final GivenJournals given = GivenJournals.NONE.with(NOTEBOOK);
    assertEquals(given, given.with(NOTEBOOK));
  }

  @Test
  @DisplayName("books are added to the ones already given")
  void withAll() {
    assertEquals(
        new GivenJournals(Set.of(NOTEBOOK, LEDGER)),
        GivenJournals.NONE.with(NOTEBOOK).withAll(Set.of(LEDGER)));
  }

  @Test
  @DisplayName("given books are saved as a sorted list of ids and read back the same")
  void codec() {
    final GivenJournals given = new GivenJournals(Set.of(NOTEBOOK, LEDGER));
    assertEquals(SAVED, GivenJournals.CODEC.encodeStart(JsonOps.INSTANCE, given).getOrThrow());
    assertEquals(given, GivenJournals.CODEC.parse(JsonOps.INSTANCE, SAVED).getOrThrow());
  }
}
