package com.grahambartley.shared.menus.client.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PagesTest {

  @ParameterizedTest(name = "{0} recipes, page {1} asked for")
  @CsvSource({
    "0,  0,  0, 1, false, false",
    "20, 0,  0, 1, false, false",
    "21, 0,  0, 2, true,  false",
    "21, 1,  1, 2, false, true",
    "21, 9,  1, 2, false, true",
    "60, 1,  1, 3, true,  true",
    "60, -1, 0, 3, true,  false",
  })
  void knowsWhereItIs(
      final int recipes,
      final int asked,
      final int page,
      final int count,
      final boolean next,
      final boolean previous) {
    final Pages pages = new Pages(recipes, asked);
    assertEquals(page, pages.page());
    assertEquals(count, pages.count());
    assertEquals(next, pages.hasNext());
    assertEquals(previous, pages.hasPrevious());
  }

  @Test
  void theLastPageShowsWhatIsLeft() {
    final List<Integer> all = IntStream.range(0, 23).boxed().toList();
    assertEquals(20, new Pages(23, 0).shown(all).size());
    assertEquals(List.of(20, 21, 22), new Pages(23, 1).shown(all));
  }
}
