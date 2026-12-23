package com.grahambartley.shared.journal.given;

import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.Identifier;

public record GivenJournals(Set<Identifier> books) {

  public static final GivenJournals NONE = new GivenJournals(Set.of());

  public static final Codec<GivenJournals> CODEC =
      Identifier.CODEC
          .listOf()
          .xmap(books -> new GivenJournals(Set.copyOf(books)), GivenJournals::inOrder);

  public GivenJournals {
    books = Set.copyOf(books);
  }

  public boolean has(final Identifier book) {
    return books.contains(book);
  }

  public GivenJournals with(final Identifier book) {
    return withAll(Set.of(book));
  }

  public GivenJournals withAll(final Set<Identifier> more) {
    final Set<Identifier> all = new HashSet<>(books);
    all.addAll(more);
    return new GivenJournals(all);
  }

  List<Identifier> inOrder() {
    return books.stream().sorted().toList();
  }
}
