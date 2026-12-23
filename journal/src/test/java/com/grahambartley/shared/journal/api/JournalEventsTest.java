package com.grahambartley.shared.journal.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JournalEventsTest {

  @Test
  @DisplayName("every listener hears how much of a journal is open")
  void progress() {
    final Journal journal = new Journal(Identifier.of("journal_test", "events"), null);
    final List<String> heard = new ArrayList<>();
    JournalEvents.PROGRESS.register(
        (player, about, share) -> heard.add("first " + about.id() + " " + share));
    JournalEvents.PROGRESS.register(
        (player, about, share) -> heard.add("second " + about.id() + " " + share));
    JournalEvents.PROGRESS.invoker().progress(null, journal, 40);
    assertEquals(List.of("first journal_test:events 40", "second journal_test:events 40"), heard);
  }
}
