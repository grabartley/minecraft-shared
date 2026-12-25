package com.grahambartley.shared.menus.recipe;

import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.recipe.KindPicker.Need;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;

public final class RecipeFit {

  private final List<StationIngredient> cells;
  private final Stock stock;
  private final List<Integer> needed;
  private final List<List<Option>> options;

  public RecipeFit(final List<StationIngredient> cells, final Stock stock, final CellRoom room) {
    this.cells = cells;
    this.stock = stock;
    this.needed =
        IntStream.range(0, cells.size()).filter(cell -> !cells.get(cell).isNone()).boxed().toList();
    this.options = needed.stream().map(cell -> optionsFor(cell, room)).toList();
  }

  private record Option(int kind, int room) {}

  public Optional<List<ItemStack>> filled(final int sets) {
    return pick(IntStream.range(0, needed.size()).boxed().toList(), sets)
        .map(
            picked -> {
              final List<ItemStack> grid =
                  new ArrayList<>(Collections.nCopies(cells.size(), ItemStack.EMPTY));
              for (int index = 0; index < needed.size(); index++) {
                final int cell = needed.get(index);
                final ItemStack kind = stock.kinds().get(picked.get(index));
                grid.set(cell, kind.copyWithCount(cells.get(cell).count() * sets));
              }
              return grid;
            });
  }

  public int mostSets() {
    int sets = 0;
    while (filled(sets + 1).isPresent()) {
      sets++;
    }
    return sets;
  }

  public List<Integer> missingCells() {
    final List<Integer> covered = new ArrayList<>();
    final List<Integer> missing = new ArrayList<>();
    for (int index = 0; index < needed.size(); index++) {
      covered.add(index);
      if (pick(covered, 1).isEmpty()) {
        covered.removeLast();
        missing.add(needed.get(index));
      }
    }
    return List.copyOf(missing);
  }

  private Optional<List<Integer>> pick(final List<Integer> wanted, final int sets) {
    return KindPicker.pick(
        wanted.stream()
            .map(
                index -> {
                  final int amount = cells.get(needed.get(index)).count() * sets;
                  return new Need(
                      amount,
                      options.get(index).stream()
                          .filter(option -> option.room() >= amount)
                          .map(Option::kind)
                          .toList());
                })
            .toList(),
        stock.counts());
  }

  private List<Option> optionsFor(final int cell, final CellRoom room) {
    final Ingredient items = cells.get(cell).items();
    final int usable = items.requiresTesting() ? stock.kinds().size() : stock.plainKinds();
    return IntStream.range(0, usable)
        .filter(kind -> items.test(stock.kinds().get(kind)))
        .mapToObj(kind -> new Option(kind, room.most(cell, stock.kinds().get(kind))))
        .toList();
  }

  @FunctionalInterface
  public interface CellRoom {

    int most(int cell, ItemStack stack);
  }
}
