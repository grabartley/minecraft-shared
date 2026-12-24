package com.grahambartley.shared.menus.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.menus.recipe.KindPicker.Need;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class KindPickerTest {

  @Test
  void leavesAKindForTheNeedThatHasNoOther() {
    assertEquals(
        Optional.of(List.of(1, 0)),
        KindPicker.pick(
            List.of(new Need(1, List.of(0, 1)), new Need(1, List.of(0))), List.of(1, 1)));
  }

  @Test
  void leavesAKindForABiggerNeed() {
    assertEquals(
        Optional.of(List.of(1, 1, 0)),
        KindPicker.pick(
            List.of(
                new Need(1, List.of(0, 1)), new Need(1, List.of(0, 1)), new Need(5, List.of(0))),
            List.of(5, 2)));
  }

  @Test
  void oneNeedIsNeverSplitOverTwoKinds() {
    assertTrue(KindPicker.pick(List.of(new Need(4, List.of(0, 1))), List.of(3, 3)).isEmpty());
  }

  @Test
  void noNeedsAreAlwaysMet() {
    assertEquals(Optional.of(List.of()), KindPicker.pick(List.of(), List.of()));
  }

  static IntStream seeds() {
    return IntStream.range(0, 400);
  }

  @ParameterizedTest
  @MethodSource("seeds")
  void findsAWayExactlyWhenTryingEveryWayFindsOne(final int seed) {
    final Random random = new Random(seed);
    final int kinds = 1 + random.nextInt(4);
    final List<Integer> stock =
        IntStream.range(0, kinds).map(kind -> random.nextInt(9)).boxed().toList();
    final List<Need> needs =
        IntStream.range(0, 1 + random.nextInt(5))
            .mapToObj(
                need ->
                    new Need(
                        1 + random.nextInt(4),
                        IntStream.range(0, kinds)
                            .filter(kind -> random.nextBoolean())
                            .boxed()
                            .toList()))
            .toList();

    final Optional<List<Integer>> picked = KindPicker.pick(needs, stock);

    assertEquals(anyWayWorks(needs, stock, kinds), picked.isPresent());
    picked.ifPresent(way -> assertTrue(works(needs, stock, way), way::toString));
  }

  private static boolean anyWayWorks(
      final List<Need> needs, final List<Integer> stock, final int kinds) {
    final int ways = (int) Math.pow(kinds, needs.size());
    return IntStream.range(0, ways)
        .anyMatch(
            way ->
                works(
                    needs,
                    stock,
                    IntStream.range(0, needs.size())
                        .map(need -> way / (int) Math.pow(kinds, need) % kinds)
                        .boxed()
                        .toList()));
  }

  private static boolean works(
      final List<Need> needs, final List<Integer> stock, final List<Integer> way) {
    final int[] left = stock.stream().mapToInt(Integer::intValue).toArray();
    for (int need = 0; need < needs.size(); need++) {
      final int kind = way.get(need);
      left[kind] -= needs.get(need).amount();
      if (left[kind] < 0 || !needs.get(need).kinds().contains(kind)) {
        return false;
      }
    }
    return true;
  }
}
