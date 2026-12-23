package com.grahambartley.shared.testserver.client;

import com.grahambartley.shared.journal.client.api.JournalPages;
import com.grahambartley.shared.journal.client.api.PlateStyle;
import com.grahambartley.shared.testserver.journal.JournalFixtures;
import net.fabricmc.api.ClientModInitializer;

public final class JournalClientFixtures implements ClientModInitializer {

  private static final int CHALK = 0xDCE8FF;
  private static final int BLUEPRINT = 0x234A86;

  @Override
  public void onInitializeClient() {
    JournalPages.live(JournalFixtures.id("tally"), TallyPage::new);
    JournalPages.plates(
        JournalFixtures.BLUEPRINTS, PlateStyle.ink(CHALK).onPaper(BLUEPRINT).unframed());
  }
}
