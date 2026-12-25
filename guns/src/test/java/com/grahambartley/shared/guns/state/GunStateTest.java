package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunStateTest {

  private static GunState full() {
    return GunState.EMPTY
        .withCharge(12)
        .withChamber(new ItemStack(Items.IRON_NUGGET))
        .withProgress(1)
        .withWear(30)
        .withSparks(4)
        .withJammed(true)
        .withSoaked(true)
        .withSpent(2)
        .withFeed(List.of(new ItemStack(Items.IRON_NUGGET, 3)))
        .withMods(Map.of("sight", new ItemStack(Items.SPYGLASS)));
  }

  @Test
  @DisplayName("an empty gun has nothing chambered and no reload under way")
  void empty() {
    assertFalse(GunState.EMPTY.chambered());
    assertFalse(GunState.EMPTY.midReload());
  }

  @Test
  @DisplayName("each with sets only its own field")
  void withers() {
    final GunState state = full();
    assertEquals(12, state.charge());
    assertTrue(state.chambered());
    assertTrue(state.midReload());
    assertEquals(30, state.wear());
    assertEquals(4, state.sparks());
    assertTrue(state.jammed());
    assertTrue(state.soaked());
    assertEquals(3, Stacks.count(state.feed()));
    assertEquals(Items.SPYGLASS, state.mods().get("sight").getItem());
    assertEquals(2, state.spent());
    assertEquals(5, state.sparked().sparks());
  }

  @ParameterizedTest(name = "charge {0}, progress {1}, wear {2}, sparks {3}")
  @CsvSource({
    "-3, -1, -2, 256, 0, 0, 0, 0",
    "4, 2, 9, 257, 4, 2, 9, 1",
    "0, 0, 0, -1, 0, 0, 0, 255"
  })
  @DisplayName("counts never go below zero and sparks wrap after 255")
  void bounds(
      final int charge,
      final int progress,
      final int wear,
      final int sparks,
      final int keptCharge,
      final int keptProgress,
      final int keptWear,
      final int keptSparks) {
    final GunState state =
        GunState.EMPTY.withCharge(charge).withProgress(progress).withWear(wear).withSparks(sparks);
    assertEquals(keptCharge, state.charge());
    assertEquals(keptProgress, state.progress());
    assertEquals(keptWear, state.wear());
    assertEquals(keptSparks, state.sparks());
  }

  @Test
  @DisplayName("the chamber holds one round and empty mods are not fitted")
  void tidy() {
    final GunState state =
        GunState.EMPTY
            .withChamber(new ItemStack(Items.IRON_NUGGET, 5))
            .withMods(Map.of("sight", ItemStack.EMPTY));
    assertEquals(1, state.chamber().getCount());
    assertEquals(Map.of(), state.mods());
  }

  @Test
  @DisplayName("the state keeps its own copies of every stack")
  void copies() {
    final ItemStack round = new ItemStack(Items.IRON_NUGGET);
    final GunState state = GunState.EMPTY.withChamber(round);
    round.setCount(0);
    assertTrue(state.chambered());
  }

  @Test
  @DisplayName("states are equal by value")
  void equality() {
    assertEquals(full(), full());
    assertEquals(full().hashCode(), full().hashCode());
    assertNotEquals(full(), full().withWear(31));
    assertNotEquals(full(), full().withSpent(3));
    assertNotEquals(full(), full().withFeed(List.of()));
    assertNotEquals(full(), full().withMods(Map.of()));
  }

  @Test
  @DisplayName("a state saves and loads the same")
  void roundTrip() {
    assertEquals(
        full(),
        GunState.CODEC
            .parse(
                JsonOps.INSTANCE, GunState.CODEC.encodeStart(JsonOps.INSTANCE, full()).getOrThrow())
            .getOrThrow());
  }

  @Test
  @DisplayName("a saved state with no fields is an empty gun")
  void emptyJson() {
    assertEquals(
        GunState.EMPTY,
        GunState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
  }

  @Test
  @DisplayName("the gun remembers its last round's type once it is empty")
  void remembersType() {
    final GunState loaded =
        GunState.EMPTY
            .withFeed(List.of(new ItemStack(Items.GOLD_NUGGET, 3)))
            .withChamber(new ItemStack(Items.IRON_NUGGET));
    assertEquals(Items.IRON_NUGGET, loaded.type().getItem());
    final GunState fed = loaded.withChamber(ItemStack.EMPTY);
    assertEquals(Items.GOLD_NUGGET, fed.type().getItem());
    final GunState spent = fed.withFeed(List.of());
    assertEquals(Items.GOLD_NUGGET, spent.type().getItem());
    assertEquals(1, spent.type().getCount());
    assertTrue(GunState.EMPTY.type().isEmpty());
  }

  @Test
  @DisplayName("a gun saved with a magazine item keeps the rounds that were in it")
  void oldMagazine() {
    final GunState state =
        GunState.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString(
                    """
                    {"chamber": {"id": "minecraft:iron_nugget", "count": 1},
                     "magazine": {"id": "old_mod:gone_magazine", "count": 1, "components": {
                       "gb_guns:magazine": [{"id": "minecraft:iron_nugget", "count": 9}]}}}
                    """))
            .getOrThrow();
    assertTrue(state.chambered());
    assertEquals(9, Stacks.count(state.feed()));
  }

  @Test
  @DisplayName("a large feed is saved in stacks the game can write")
  void largeFeed() {
    GunState state = GunState.EMPTY;
    for (int round = 0; round < 150; round++) {
      state = state.withFeed(Stacks.pushed(state.feed(), new ItemStack(Items.IRON_NUGGET)));
    }
    final GunState read =
        GunState.CODEC
            .parse(
                JsonOps.INSTANCE, GunState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow())
            .getOrThrow();
    assertEquals(150, Stacks.count(read.feed()));
  }
}
