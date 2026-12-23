package com.grahambartley.shared.journal;

import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.api.Journals;
import net.minecraft.util.Identifier;

public final class TestJournals {

  public static final Journal NOTEBOOK = journal("notebook");
  public static final Journal LEDGER = journal("ledger");

  private TestJournals() {}

  static void register() {}

  private static Journal journal(final String name) {
    return Journals.register(Identifier.of("journal_test", name));
  }
}
