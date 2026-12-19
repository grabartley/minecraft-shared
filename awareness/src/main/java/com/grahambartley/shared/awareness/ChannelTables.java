package com.grahambartley.shared.awareness;

import com.grahambartley.shared.awareness.api.Watcher;
import com.grahambartley.shared.awareness.level.PairTable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;

public final class ChannelTables {

  private static final Map<Identifier, PairTable<Watcher>> TABLES = new LinkedHashMap<>();

  private ChannelTables() {}

  public static synchronized void add(final Identifier channel, final PairTable<Watcher> table) {
    if (TABLES.putIfAbsent(channel, table) != null) {
      throw new IllegalStateException("Awareness channel " + channel + " already has a table");
    }
  }

  public static synchronized PairTable<Watcher> of(final Identifier channel) {
    final PairTable<Watcher> table = TABLES.get(channel);
    if (table == null) {
      throw new IllegalArgumentException("No awareness channel " + channel);
    }
    return table;
  }

  public static synchronized List<PairTable<Watcher>> all() {
    return List.copyOf(TABLES.values());
  }
}
