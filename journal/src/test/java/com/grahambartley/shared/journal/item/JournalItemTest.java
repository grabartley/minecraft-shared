package com.grahambartley.shared.journal.item;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.journal.TestJournals;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class JournalItemTest {

  @ParameterizedTest
  @EnumSource(Hand.class)
  @DisplayName("using a journal takes the action and keeps the book in hand")
  void use(final Hand hand) {
    final ItemStack stack = new ItemStack(TestJournals.NOTEBOOK.item());
    final PlayerEntity reader = mock(PlayerEntity.class);
    when(reader.getStackInHand(hand)).thenReturn(stack);
    final TypedActionResult<ItemStack> result =
        TestJournals.NOTEBOOK.item().use(mock(World.class), reader, hand);
    assertTrue(result.getResult().isAccepted());
    assertSame(stack, result.getValue());
  }
}
