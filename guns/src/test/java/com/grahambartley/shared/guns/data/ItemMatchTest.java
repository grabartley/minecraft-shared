package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ItemMatchTest {

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "minecraft:iron_nugget, minecraft:iron_nugget, false",
    "iron_nugget, minecraft:iron_nugget, false",
    "#c:ammunition, c:ammunition, true",
    "#c:ammunition/silver, c:ammunition/silver, true"
  })
  @DisplayName("a match is an item id, or a tag when it starts with #")
  void parse(final String text, final String id, final boolean tag) {
    final ItemMatch match = ItemMatch.parse(text).getOrThrow();
    assertEquals(new ItemMatch(Identifier.of(id), tag), match);
    assertEquals(tag ? "#" + id : id, match.asString());
  }

  @Test
  @DisplayName("a match that is not a valid id is an error")
  void invalid() {
    assertTrue(ItemMatch.parse("Not An Id").error().isPresent());
    assertTrue(ItemMatch.parse("#bad id").error().isPresent());
  }

  @Test
  @DisplayName("an item match matches only that item, and never an empty stack")
  void matchesItem() {
    final ItemMatch nugget = ItemMatch.item(Identifier.ofVanilla("iron_nugget"));
    assertTrue(nugget.matches(new ItemStack(Items.IRON_NUGGET, 3)));
    assertFalse(nugget.matches(new ItemStack(Items.GOLD_NUGGET)));
    assertFalse(nugget.matches(ItemStack.EMPTY));
  }

  @Test
  @DisplayName("an item match lists its item, and an unknown id lists nothing")
  void items() {
    assertEquals(
        List.of(Items.IRON_NUGGET),
        ItemMatch.item(Identifier.ofVanilla("iron_nugget")).items().toList());
    assertEquals(
        Optional.of(Items.IRON_NUGGET),
        ItemMatch.item(Identifier.ofVanilla("iron_nugget")).first());
    assertEquals(Optional.empty(), ItemMatch.item(Identifier.of("nowhere", "ball")).first());
  }

  @Test
  @DisplayName("a tag match keeps the tag's id")
  void tag() {
    final TagKey<net.minecraft.item.Item> ammunition =
        TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "ammunition"));
    assertEquals(new ItemMatch(Identifier.of("c", "ammunition"), true), ItemMatch.tag(ammunition));
  }
}
