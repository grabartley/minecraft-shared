package com.grahambartley.shared.journal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class MinecraftBootstrapExtensionTest {

  @Test
  @DisplayName("tests find mod services through the loader the game itself uses")
  void contextLoader() {
    assertSame(getClass().getClassLoader(), Thread.currentThread().getContextClassLoader());
  }

  @Test
  @DisplayName("vanilla items are registered once the game is bootstrapped")
  void registersItems() {
    assertTrue(Registries.ITEM.containsId(Identifier.ofVanilla("iron_nugget")));
    assertEquals(Identifier.ofVanilla("iron_nugget"), Registries.ITEM.getId(Items.IRON_NUGGET));
  }
}
