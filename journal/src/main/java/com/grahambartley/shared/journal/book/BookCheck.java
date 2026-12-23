package com.grahambartley.shared.journal.book;

import com.grahambartley.shared.journal.JournalModule;
import com.grahambartley.shared.journal.api.Journal;
import java.util.List;
import net.minecraft.server.MinecraftServer;

public final class BookCheck {

  private BookCheck() {}

  public static List<String> problems(final MinecraftServer server, final Journal journal) {
    return BookFiles.of(journal.id()).problems(id -> server.getAdvancementLoader().get(id) != null);
  }

  public static void logProblems(final MinecraftServer server) {
    for (final Journal journal : RegisteredJournals.all()) {
      for (final String problem : problems(server, journal)) {
        JournalModule.LOGGER.warn("Journal {}: {}", journal.id(), problem);
      }
    }
  }
}
