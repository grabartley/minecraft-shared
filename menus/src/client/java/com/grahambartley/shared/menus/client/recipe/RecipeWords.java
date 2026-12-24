package com.grahambartley.shared.menus.client.recipe;

import com.grahambartley.shared.menus.api.StationIngredient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

final class RecipeWords {

  private RecipeWords() {}

  private record Need(Ingredient items, int count, boolean missing) {}

  static Text tooltip(
      final ListedRecipe listed, final List<Text> result, final IngredientTurns turns) {
    final List<Text> lines = new ArrayList<>(result);
    lines.add(Text.translatable("gb_menus.recipes.needs").formatted(Formatting.GRAY));
    for (final Need need : needs(listed)) {
      final MutableText line =
          line(need, items -> turns.shown(StationIngredient.one(items)).getName());
      lines.add(
          need.missing()
              ? Text.translatable("gb_menus.recipes.missing", line).formatted(Formatting.RED)
              : line.formatted(Formatting.GRAY));
    }
    return ScreenTexts.joinLines(lines);
  }

  static Text narration(final ListedRecipe listed) {
    final List<Text> sentences = new ArrayList<>();
    for (final Need need : needs(listed)) {
      final MutableText line = line(need, RecipeWords::spokenName);
      sentences.add(
          need.missing() ? Text.translatable("gb_menus.recipes.missing.narration", line) : line);
    }
    return Text.translatable("gb_menus.recipes.needs")
        .append(ScreenTexts.SPACE)
        .append(ScreenTexts.joinSentences(sentences.toArray(Text[]::new)));
  }

  private static MutableText line(final Need need, final Function<Ingredient, Text> name) {
    return Text.translatable("gb_menus.recipes.ingredient", need.count(), name.apply(need.items()));
  }

  private static Text spokenName(final Ingredient items) {
    final ItemStack[] options = items.getMatchingStacks();
    if (options.length == 0) {
      return ItemStack.EMPTY.getName();
    }
    return options.length == 1
        ? options[0].getName()
        : Text.translatable("gb_menus.recipes.or_similar.narration", options[0].getName());
  }

  private static List<Need> needs(final ListedRecipe listed) {
    final List<Need> needs = new ArrayList<>();
    final List<Integer> missingCells = listed.missing();
    for (int cell = 0; cell < listed.cells().size(); cell++) {
      final StationIngredient ingredient = listed.cells().get(cell);
      if (ingredient.isNone()) {
        continue;
      }
      int same = 0;
      while (same < needs.size() && !sameItems(needs.get(same).items(), ingredient.items())) {
        same++;
      }
      final boolean missing = missingCells.contains(cell);
      if (same == needs.size()) {
        needs.add(new Need(ingredient.items(), ingredient.count(), missing));
      } else {
        final Need before = needs.get(same);
        needs.set(
            same,
            new Need(
                before.items(), before.count() + ingredient.count(), before.missing() || missing));
      }
    }
    return needs;
  }

  private static boolean sameItems(final Ingredient one, final Ingredient other) {
    if (one.getCustomIngredient() == null || other.getCustomIngredient() == null) {
      return one.getCustomIngredient() == other.getCustomIngredient() && one.equals(other);
    }
    return Arrays.equals(
        one.getMatchingStacks(),
        other.getMatchingStacks(),
        (first, second) -> ItemStack.areEqual(first, second) ? 0 : 1);
  }
}
