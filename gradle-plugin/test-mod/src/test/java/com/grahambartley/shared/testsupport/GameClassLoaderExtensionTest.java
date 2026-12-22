package com.grahambartley.shared.testsupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GameClassLoaderExtensionTest {

  @BeforeAll
  static void bootstrapMinecraft() {
    SharedConstants.createGameVersion();
    Bootstrap.initialize();
  }

  @Test
  void testsRunWithTheGameClassLoaderAsTheContextLoader() {
    assertSame(ItemStack.class.getClassLoader(), Thread.currentThread().getContextClassLoader());
  }

  @ParameterizedTest
  @CsvSource({"1, 1, 0", "16, 4, 12", "64, 63, 1"})
  void stacksSplitWithGeckolibLoadedAndNoSetupOfTheModsOwn(int count, int taken, int left) {
    ItemStack stack = new ItemStack(Items.BREAD, count);

    ItemStack split = stack.split(taken);

    assertEquals(taken, split.getCount());
    assertEquals(left, stack.getCount());
  }
}
