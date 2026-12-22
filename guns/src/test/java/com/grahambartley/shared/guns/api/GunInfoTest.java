package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunInfoTest {

  private static final String REVOLVER =
      """
      {
        "hands": "two",
        "action": "burst",
        "feed": "by_hand",
        "ammo": "minecraft:iron_nugget",
        "speedloader": "minecraft:chain",
        "reload_steps": [{"name": "load", "action": "insert_round"}],
        "stats": {"damage": 7},
        "mod_slots": {"sight": ["minecraft:spyglass"], "barrel": ["minecraft:flint"]},
        "repair": "minecraft:iron_ingot"
      }
      """;

  @Test
  @DisplayName("a gun file reads as the gun it describes")
  void parses() {
    final GunInfo gun =
        GunInfo.parse(TestItems.PISTOL_ID, JsonParser.parseString(REVOLVER)).getOrThrow();
    assertEquals(TestItems.PISTOL_ID, gun.id());
    assertEquals(Hands.TWO, gun.hands());
    assertEquals(FireAction.BURST, gun.action());
    assertEquals(Feed.BY_HAND, gun.feed());
    assertEquals(7.0, gun.stats().get(GunStat.DAMAGE));
    assertEquals(Set.of("sight", "barrel"), gun.modSlots());
    assertTrue(gun.fires(new ItemStack(Items.IRON_NUGGET)));
    assertFalse(gun.fires(new ItemStack(Items.GOLD_NUGGET)));
    assertTrue(gun.speedloadedBy(new ItemStack(Items.CHAIN)));
    assertTrue(gun.repairedBy(new ItemStack(Items.IRON_INGOT)));
  }

  @Test
  @DisplayName("a file that is not a gun says so")
  void refusesBadFile() {
    assertTrue(GunInfo.parse(TestItems.PISTOL_ID, JsonParser.parseString("{}")).isError());
  }
}
