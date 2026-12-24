package com.grahambartley.shared.menus.client.recipe;

import java.util.List;

record Pages(int recipes, int page) {

  static final int COLUMNS = 5;
  static final int ROWS = 4;
  static final int SIZE = COLUMNS * ROWS;

  Pages {
    page = Math.clamp(page, 0, last(recipes));
  }

  private static int last(final int recipes) {
    return Math.max(0, (recipes - 1) / SIZE);
  }

  int count() {
    return last(recipes) + 1;
  }

  boolean hasNext() {
    return page < last(recipes);
  }

  boolean hasPrevious() {
    return page > 0;
  }

  <R> List<R> shown(final List<R> all) {
    return all.subList(page * SIZE, Math.min(all.size(), (page + 1) * SIZE));
  }
}
