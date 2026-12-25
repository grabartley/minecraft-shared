package com.grahambartley.shared.journal.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.journal.TestJournals;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class RegisteredJournalsTest {

  @Test
  @DisplayName("a journal is a single item under the id of its book")
  void item() {
    assertSame(TestJournals.NOTEBOOK.item(), Registries.ITEM.get(TestJournals.NOTEBOOK.id()));
    assertEquals(1, TestJournals.NOTEBOOK.item().getMaxCount());
  }

  @Test
  @DisplayName("every registered journal is kept for the checks and the progress event")
  void all() {
    assertTrue(
        RegisteredJournals.all().containsAll(List.of(TestJournals.NOTEBOOK, TestJournals.LEDGER)));
  }
}
