package com.grahambartley.shared.journal;

import com.grahambartley.shared.journal.book.BookCheck;
import com.grahambartley.shared.journal.book.BookProgress;
import com.grahambartley.shared.journal.given.GivenAttachment;
import com.grahambartley.shared.journal.given.JoinGifts;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class JournalMod implements ModInitializer {

  @Override
  public void onInitialize() {
    GivenAttachment.register();
    ServerLifecycleEvents.SERVER_STARTED.register(BookCheck::logProblems);
    ServerPlayConnectionEvents.JOIN.register(
        (handler, sender, server) -> {
          JoinGifts.handOver(handler.getPlayer());
          BookProgress.tellNextTick(handler.getPlayer());
        });
  }
}
