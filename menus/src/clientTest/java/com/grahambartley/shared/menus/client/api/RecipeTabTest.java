package com.grahambartley.shared.menus.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class RecipeTabTest {

  @Test
  void keepsItsIconWhenTheStackItWasMadeFromChanges() {
    final ItemStack icon = new ItemStack(Items.ARROW);
    final RecipeTab tab = new RecipeTab(Text.literal("Ammo"), icon, recipe -> true);
    icon.setCount(9);
    assertEquals(1, tab.icon().getCount());
  }

  @Test
  void needsANameAndARule() {
    final ItemStack icon = new ItemStack(Items.ARROW);
    final Text name = Text.literal("Ammo");
    assertThrows(NullPointerException.class, () -> new RecipeTab(null, icon, recipe -> true));
    assertThrows(NullPointerException.class, () -> new RecipeTab(name, icon, null));
  }
}
