package com.grahambartley.shared.journal.client.page;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import vazkii.patchouli.client.book.gui.GuiBookEntry;

final class OpenBooks {

  private OpenBooks() {}

  static GuiBookEntry at(final int left, final int top) {
    final GuiBookEntry book = mock(GuiBookEntry.class, CALLS_REAL_METHODS);
    book.bookLeft = left;
    book.bookTop = top;
    return book;
  }
}
