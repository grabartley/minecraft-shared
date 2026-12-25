package com.grahambartley.shared.menus.recipe;

import static com.grahambartley.shared.menus.TestRecipes.id;
import static com.grahambartley.shared.menus.TestRecipes.making;
import static com.grahambartley.shared.menus.TestRecipes.need;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.menus.TestStation;
import com.grahambartley.shared.menus.api.StationRecipe;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class StationFillingTest {

  private final StationRecipe torch =
      making(Items.TORCH, need(1, Items.COAL), need(1, Items.STICK));
  private final StationRecipe tooBig =
      making(Items.BOW, need(1, Items.COAL), need(1, Items.COAL), need(1, Items.COAL));
  private final StationRecipe lantern =
      making(Items.LANTERN, need(1, Items.COAL), need(1, Items.STICK));
  private final TestStation station = new TestStation(torch, tooBig, lantern);
  private final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
  private final PlayerInventory inventory = new PlayerInventory(player);

  @BeforeEach
  void openTheStation() {
    when(player.getInventory()).thenReturn(inventory);
    player.currentScreenHandler = station;
    inventory.setStack(4, new ItemStack(Items.COAL, 8));
    inventory.setStack(20, new ItemStack(Items.STICK, 2));
  }

  private void assertNothingMoved() {
    assertEquals(8, inventory.getStack(4).getCount());
    assertEquals(2, inventory.getStack(20).getCount());
    assertTrue(station.items.isEmpty());
    assertNull(station.lastFilled);
  }

  @Test
  void movesAListedRecipeIntoTheGrid() {
    assertTrue(StationFilling.fill(player, torch.id(), true));
    assertEquals(6, inventory.getStack(4).getCount());
    assertTrue(inventory.getStack(20).isEmpty());
    assertEquals(2, station.items.getStack(1).getCount());
    assertEquals(2, station.items.getStack(2).getCount());
  }

  @Test
  void tellsTheStationWhichRecipeWasPickedOnceTheGridIsFull() {
    StationFilling.fill(player, torch.id(), false);
    assertSame(torch, station.lastFilled);
    StationFilling.fill(player, lantern.id(), false);
    assertSame(lantern, station.lastFilled);
    assertEquals(List.of("1 minecraft:coal", "1 minecraft:stick"), station.gridWhenFilled);
  }

  @Test
  void ignoresARecipeTheStationDoesNotList() {
    assertFalse(StationFilling.fill(player, id("other"), false));
    assertNothingMoved();
  }

  @Test
  void ignoresARecipeTooBigForTheGrid() {
    assertFalse(StationFilling.fill(player, tooBig.id(), false));
    assertNothingMoved();
  }

  @Test
  void ignoresAPlayerWithNoStationOpen() {
    player.currentScreenHandler = mock(PlayerScreenHandler.class);
    assertFalse(StationFilling.fill(player, torch.id(), false));
    assertNothingMoved();
  }

  @Test
  void ignoresAPlayerWhoCannotUseTheStation() {
    station.usable = false;
    assertFalse(StationFilling.fill(player, torch.id(), false));
    assertNothingMoved();
  }

  @Test
  void ignoresASpectator() {
    when(player.isSpectator()).thenReturn(true);
    assertFalse(StationFilling.fill(player, torch.id(), false));
    assertNothingMoved();
  }
}
