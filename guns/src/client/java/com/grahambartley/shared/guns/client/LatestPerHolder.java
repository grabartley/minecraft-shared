package com.grahambartley.shared.guns.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

final class LatestPerHolder<T> {

  private record Held<T>(int holder, T value) {}

  private final int most;
  private final List<Held<T>> held = new ArrayList<>();

  LatestPerHolder(final int most) {
    this.most = most;
  }

  Optional<T> add(final int holder, final T value) {
    final List<Held<T>> theirs = held.stream().filter(one -> one.holder() == holder).toList();
    held.add(new Held<>(holder, value));
    if (theirs.size() < most) {
      return Optional.empty();
    }
    held.remove(theirs.getFirst());
    return Optional.of(theirs.getFirst().value());
  }

  boolean isEmpty() {
    return held.isEmpty();
  }

  List<T> all() {
    return held.stream().map(Held::value).toList();
  }

  void removeIf(final Predicate<T> done) {
    held.removeIf(one -> done.test(one.value()));
  }

  void clear() {
    held.clear();
  }
}
