package com.grahambartley.shared.journal.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.journal.TestJournals;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class JournalsTest {

  private final PlayerEntity player = mock(PlayerEntity.class);
  private final PlayerInventory inventory = new PlayerInventory(player);

  @BeforeEach
  void inventory() {
    when(player.getInventory()).thenReturn(inventory);
  }

  @ParameterizedTest(name = "slot {0}")
  @ValueSource(ints = {0, 8, 35, 40})
  @DisplayName("a player carries a journal wherever it sits, the offhand included")
  void carries(final int slot) {
    inventory.setStack(slot, new ItemStack(TestJournals.NOTEBOOK.item()));
    assertTrue(Journals.carries(player, TestJournals.NOTEBOOK));
    assertFalse(Journals.carries(player, TestJournals.LEDGER));
  }

  @Test
  @DisplayName("any other book is not a journal")
  void carriesNone() {
    inventory.setStack(0, new ItemStack(Items.WRITTEN_BOOK));
    assertFalse(Journals.carries(player, TestJournals.NOTEBOOK));
  }
}
