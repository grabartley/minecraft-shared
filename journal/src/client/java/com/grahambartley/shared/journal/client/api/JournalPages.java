package com.grahambartley.shared.journal.client.api;

import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.client.page.LivePageComponent;
import com.grahambartley.shared.journal.client.page.PlateStyles;
import java.util.function.Supplier;
import net.minecraft.util.Identifier;

public final class JournalPages {

  private JournalPages() {}

  public static void live(final Identifier type, final Supplier<LivePage> page) {
    LivePageComponent.register(type, page);
  }

  public static void plates(final Journal journal, final PlateStyle style) {
    PlateStyles.set(journal.id(), style);
  }
}
