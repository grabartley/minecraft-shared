package com.grahambartley.shared.journal.book;

import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.item.JournalItem;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class RegisteredJournals {

  private static final List<Journal> JOURNALS = new CopyOnWriteArrayList<>();

  private RegisteredJournals() {}

  public static Journal register(final Identifier id) {
    final Item item =
        Registry.register(
            Registries.ITEM, id, new JournalItem(id, new Item.Settings().maxCount(1)));
    final Journal journal = new Journal(id, item);
    JOURNALS.add(journal);
    return journal;
  }

  static List<Journal> all() {
    return List.copyOf(JOURNALS);
  }
}
