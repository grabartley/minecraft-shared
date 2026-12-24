package com.grahambartley.shared.menus.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

final class KindPicker {

  private static final int NOTHING = -1;

  private final List<Need> needs;
  private final int[] stock;
  private final int[] picked;
  private final List<Integer> searched;
  private final List<Integer> matched;
  private final Set<List<Integer>> deadEnds = new HashSet<>();

  private KindPicker(final List<Need> needs, final List<Integer> stock) {
    this.needs = needs;
    this.stock = stock.stream().mapToInt(Integer::intValue).toArray();
    this.picked = new int[needs.size()];
    Arrays.fill(picked, NOTHING);
    final int commonAmount = commonAmount(needs);
    this.matched =
        IntStream.range(0, needs.size())
            .filter(need -> needs.get(need).amount() == commonAmount)
            .boxed()
            .toList();
    this.searched =
        IntStream.range(0, needs.size())
            .filter(need -> needs.get(need).amount() != commonAmount)
            .boxed()
            .sorted(Comparator.comparingInt(need -> -needs.get(need).amount()))
            .toList();
  }

  record Need(int amount, List<Integer> kinds) {}

  static Optional<List<Integer>> pick(final List<Need> needs, final List<Integer> stock) {
    final KindPicker picker = new KindPicker(needs, stock);
    return picker.search(0)
        ? Optional.of(Arrays.stream(picker.picked).boxed().toList())
        : Optional.empty();
  }

  private static int commonAmount(final List<Need> needs) {
    final Map<Integer, Long> amounts =
        needs.stream().collect(Collectors.groupingBy(Need::amount, Collectors.counting()));
    return amounts.isEmpty()
        ? 0
        : Collections.max(amounts.entrySet(), Map.Entry.comparingByValue()).getKey();
  }

  private boolean search(final int step) {
    if (step == searched.size()) {
      return matchTheRest();
    }
    final List<Integer> state = new ArrayList<>(Arrays.stream(stock).boxed().toList());
    state.add(step);
    if (deadEnds.contains(state)) {
      return false;
    }
    final int need = searched.get(step);
    final int amount = needs.get(need).amount();
    for (final int kind : needs.get(need).kinds()) {
      if (stock[kind] >= amount) {
        stock[kind] -= amount;
        picked[need] = kind;
        if (search(step + 1)) {
          return true;
        }
        stock[kind] += amount;
      }
    }
    deadEnds.add(state);
    return false;
  }

  private boolean matchTheRest() {
    matched.forEach(need -> picked[need] = NOTHING);
    return matched.stream().allMatch(need -> match(need, new boolean[stock.length]));
  }

  private boolean match(final int need, final boolean[] tried) {
    final int amount = needs.get(need).amount();
    for (final int kind : needs.get(need).kinds()) {
      if (tried[kind]) {
        continue;
      }
      tried[kind] = true;
      final List<Integer> holders =
          matched.stream().filter(other -> picked[other] == kind).toList();
      if (holders.size() < stock[kind] / amount
          || holders.stream().anyMatch(holder -> match(holder, tried))) {
        picked[need] = kind;
        return true;
      }
    }
    return false;
  }
}
