package com.grahambartley.shared.journal.client.api;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LivePageTest {

  @Test
  @DisplayName("a page that only draws leaves clicks to the book")
  void click() {
    final LivePage page = view -> {};
    assertFalse(page.click(null, 10, 10, 0));
  }
}
