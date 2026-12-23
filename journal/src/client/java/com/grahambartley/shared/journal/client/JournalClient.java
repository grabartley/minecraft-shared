package com.grahambartley.shared.journal.client;

import com.grahambartley.shared.journal.client.page.PlateComponent;
import net.fabricmc.api.ClientModInitializer;

public final class JournalClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    PlateComponent.register();
  }
}
