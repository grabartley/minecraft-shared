package com.grahambartley.shared.journal.given;

import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.api.Journals;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.minecraft.server.network.ServerPlayerEntity;

public final class JoinGifts {

  private static final List<Function<ServerPlayerEntity, Optional<Journal>>> OWED =
      new CopyOnWriteArrayList<>();

  private JoinGifts() {}

  public static void add(final Function<ServerPlayerEntity, Optional<Journal>> owed) {
    OWED.add(owed);
  }

  public static void handOver(final ServerPlayerEntity player) {
    for (final Function<ServerPlayerEntity, Optional<Journal>> owed : OWED) {
      owed.apply(player).ifPresent(journal -> Journals.giveOnce(player, journal));
    }
  }
}
