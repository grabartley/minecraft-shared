package com.grahambartley.shared.journal.api;

import com.grahambartley.shared.journal.given.GivenAdoptions;
import java.util.Map;
import net.minecraft.util.Identifier;

public final class JournalMigration {

  private JournalMigration() {}

  public static void adoptGiven(final Identifier attachmentId, final Map<String, Journal> names) {
    GivenAdoptions.add(attachmentId, names);
  }
}
