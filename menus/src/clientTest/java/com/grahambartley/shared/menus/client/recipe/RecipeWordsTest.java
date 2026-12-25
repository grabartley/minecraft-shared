package com.grahambartley.shared.menus.client.recipe;

import static com.grahambartley.shared.menus.TestRecipes.making;
import static com.grahambartley.shared.menus.TestRecipes.named;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static com.grahambartley.shared.menus.TestRecipes.stacks;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationIngredient;
import com.grahambartley.shared.menus.recipe.Stock;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Language;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class RecipeWordsTest {

  private static final StationIngredient COAL = need(1, Items.COAL, Items.CHARCOAL);
  private static final StationIngredient STICK = need(1, Items.STICK);

  private static Language game;

  private final IngredientTurns turns = new IngredientTurns();

  @BeforeAll
  static void speakEnglish() {
    game = Language.getInstance();
    Language.setInstance(new TestLanguage(game, "en_us"));
  }

  @AfterAll
  static void restore() {
    Language.setInstance(game);
  }

  private static ListedRecipe torch(final ItemStack... held) {
    return ListedRecipe.of(
        making(Items.TORCH, COAL, STICK, STICK, need(12, Items.FLINT)),
        new StationGrid(0, 3, 3),
        Stock.of(stacks(held)),
        (cell, stack) -> 64);
  }

  private Text tooltip(final ItemStack... held) {
    return RecipeWords.tooltip(torch(held), List.of(Text.literal("Torch")), turns);
  }

  @Test
  void theTooltipMarksWhatIsMissingWithACross() {
    assertEquals(
        """
        Torch
        Needs:
        ✘ 1 × Coal
        2 × Stick
        ✘ 12 × Flint""",
        tooltip(new ItemStack(Items.STICK, 2), new ItemStack(Items.FLINT, 11)).getString());
  }

  @Test
  void ingredientsWithTheirOwnRulesAreAddedTogetherOnlyWhenTheyLookTheSame() {
    final ListedRecipe listed =
        ListedRecipe.of(
            making(
                Items.TORCH,
                named(Items.STICK, "Twig"),
                named(Items.STICK, "Twig"),
                named(Items.FLINT, "Shard"),
                StationIngredient.one(Ingredient.ofItems(Items.COAL))),
            new StationGrid(0, 3, 3),
            Stock.of(List.of()),
            (cell, stack) -> 64);
    assertEquals(
        List.of("✘ 2 × Twig", "✘ 1 × Shard", "✘ 1 × Coal"),
        RecipeWords.tooltip(listed, List.of(), turns).getString().lines().skip(1).toList());
  }

  @Test
  void onlyMissingLinesAreRed() {
    final List<String> red = new ArrayList<>();
    tooltip(new ItemStack(Items.STICK, 2), new ItemStack(Items.COAL))
        .visit(
            (style, words) -> {
              if (TextColor.fromFormatting(Formatting.RED).equals(style.getColor())) {
                red.add(words);
              }
              return Optional.empty();
            },
            Style.EMPTY);
    assertEquals("✘ 12 × Flint", String.join("", red));
  }

  @Test
  void anIngredientShortOfSomeOfItsItemsIsMissing() {
    assertEquals(
        "✘ 2 × Stick",
        tooltip(new ItemStack(Items.STICK)).getString().lines().skip(3).findFirst().orElseThrow());
  }

  @Test
  void anIngredientThatTakesSeveralItemsShowsThemInTurn() {
    turns.pass(30.0f);
    assertEquals("✘ 1 × Charcoal", tooltip().getString().lines().skip(2).findFirst().orElseThrow());
  }

  @Test
  void theNarratorHearsEveryIngredientAndDoesNotRelyOnTurns() {
    turns.pass(30.0f);
    assertEquals(
        "Needs: Missing: 1 × Coal or similar. 2 × Stick. Missing: 12 × Flint",
        RecipeWords.narration(torch(new ItemStack(Items.STICK, 2))).getString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de_de", "es_es", "fr_fr", "pt_br", "ru_ru", "zh_cn"})
  void everyLanguageHasTheSameTextsWithTheSamePlaces(final String code) {
    assertEquals(places(TestLanguage.load("en_us")), places(TestLanguage.load(code)));
  }

  private static Map<String, Long> places(final Map<String, String> texts) {
    return texts.entrySet().stream()
        .collect(
            Collectors.toMap(
                Map.Entry::getKey,
                text -> text.getValue().chars().filter(letter -> letter == '%').count()));
  }
}
