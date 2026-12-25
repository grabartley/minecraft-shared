package com.grahambartley.shared.journal.given;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class HandingTest {

  private static final int SLOTS = 36;

  @ParameterizedTest(name = "first {0} slots full, slot {1} in hand: slot {2}")
  @CsvSource({"0, 0, 1", "0, 4, 0", "1, 1, 2", "8, 8, 9", "35, 0, 35", "35, 35, -1", "36, 0, -1"})
  @DisplayName("a book goes in the first free slot but never the empty hand in use")
  void spareSlot(final int full, final int selected, final int expected) {
    final List<ItemStack> main = new ArrayList<>();
    main.addAll(Collections.nCopies(full, new ItemStack(Items.BREAD)));
    main.addAll(Collections.nCopies(SLOTS - full, ItemStack.EMPTY));
    assertEquals(expected, Handing.spareSlot(main, selected));
  }
}
