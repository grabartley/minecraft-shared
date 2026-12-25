package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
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

  @Test
  @DisplayName("mods fitted to a gun change its stats together, each by its amount for that gun")
  void withMods() {
    final GunInfo gun =
        GunInfo.parse(TestItems.PISTOL_ID, JsonParser.parseString(REVOLVER)).getOrThrow();
    final GunModInfo sight = mod("sight", "{\"damage\": {\"multiply\": 0.5}}", "{}");
    final GunModInfo barrel =
        mod(
            "barrel",
            "{\"damage\": {\"multiply\": 3}}",
            "{\"" + TestItems.PISTOL_ID + "\": {\"damage\": {\"multiply\": 2}}}");
    assertEquals(3.5, gun.with(List.of(sight)).stats().get(GunStat.DAMAGE));
    assertEquals(7.0, gun.with(List.of(sight, barrel)).stats().get(GunStat.DAMAGE));
    assertEquals(7.0, gun.stats().get(GunStat.DAMAGE));
  }

  private static GunModInfo mod(final String slot, final String changes, final String onGuns) {
    return GunModInfo.parse(
            JsonParser.parseString(
                "{\"items\": \"minecraft:flint\", \"slot\": \""
                    + slot
                    + "\", \"changes\": "
                    + changes
                    + ", \"on_guns\": "
                    + onGuns
                    + "}"))
        .getOrThrow();
  }

  @Test
  @DisplayName("a gun takes a mod only in the slot that lists it")
  void takes() {
    final GunInfo gun =
        GunInfo.parse(TestItems.PISTOL_ID, JsonParser.parseString(REVOLVER)).getOrThrow();
    assertTrue(gun.takes(new ItemStack(Items.SPYGLASS), "sight"));
    assertFalse(gun.takes(new ItemStack(Items.SPYGLASS), "barrel"));
    assertFalse(gun.takes(new ItemStack(Items.SPYGLASS), "stock"));
  }
}
