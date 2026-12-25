package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunModInfoTest {

  private static GunModInfo parsed(final String json) {
    return GunModInfo.parse(JsonParser.parseString(json)).getOrThrow();
  }

  @Test
  @DisplayName("a gun mod's file reads as the mod it describes")
  void parses() {
    final GunModInfo mod =
        parsed(
            "{\"items\": \"minecraft:flint\", \"slot\": \"muzzle\", \"worn\": \"minecraft:stick\"}");
    assertEquals("muzzle", mod.slot());
    assertTrue(mod.describes(new ItemStack(Items.FLINT)));
    assertFalse(mod.describes(new ItemStack(Items.STICK)));
    assertEquals(Optional.of(Items.STICK), mod.wornInto());
  }

  @Test
  @DisplayName("a mod with no worn item wears into nothing")
  void noWornItem() {
    assertEquals(
        Optional.empty(),
        parsed("{\"items\": \"minecraft:flint\", \"slot\": \"muzzle\"}").wornInto());
  }

  @Test
  @DisplayName("a file that is not a gun mod says so")
  void refusesBadFile() {
    assertTrue(GunModInfo.parse(JsonParser.parseString("{}")).isError());
  }
}
