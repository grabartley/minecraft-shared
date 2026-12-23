package com.grahambartley.shared.journal.book;

import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.api.JournalEvents;
import net.minecraft.advancement.Advancement;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementFrame;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTask;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class BookProgress {

  private BookProgress() {}

  public static void tellNextTick(final ServerPlayerEntity player) {
    final MinecraftServer server = player.getServer();
    if (server != null) {
      server.send(new ServerTask(server.getTicks(), () -> tell(player)));
    }
  }

  private static void tell(final ServerPlayerEntity player) {
    if (player.isRemoved()) {
      return;
    }
    for (final Journal journal : RegisteredJournals.all()) {
      JournalEvents.PROGRESS.invoker().progress(player, journal, openShare(player, journal));
    }
  }

  public static int openShare(final ServerPlayerEntity player, final Journal journal) {
    return BookFiles.of(journal.id())
        .openShare(id -> counted(advancement(player, id)), id -> earned(player, id));
  }

  public static boolean isOpen(
      final ServerPlayerEntity player, final Journal journal, final Identifier entry) {
    return BookFiles.of(journal.id())
        .entry(entry)
        .advancement()
        .map(id -> earned(player, id))
        .orElse(true);
  }

  static boolean counted(final boolean hidden, final AdvancementFrame frame, final int steps) {
    return !hidden && !(frame == AdvancementFrame.CHALLENGE && steps > 1);
  }

  private static boolean counted(final AdvancementEntry entry) {
    if (entry == null) {
      return false;
    }
    final Advancement advancement = entry.value();
    return advancement
        .display()
        .map(
            display ->
                counted(
                    display.isHidden(), display.getFrame(), advancement.requirements().getLength()))
        .orElse(false);
  }

  private static boolean earned(final ServerPlayerEntity player, final Identifier id) {
    final AdvancementEntry entry = advancement(player, id);
    return entry != null && player.getAdvancementTracker().getProgress(entry).isDone();
  }

  private static AdvancementEntry advancement(
      final ServerPlayerEntity player, final Identifier id) {
    return player.getServerWorld().getServer().getAdvancementLoader().get(id);
  }
}
