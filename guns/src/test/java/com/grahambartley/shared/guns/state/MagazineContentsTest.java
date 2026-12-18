package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class MagazineContentsTest {

  @Test
  @DisplayName("a magazine loads rounds on top and fires them from the top")
  void loadsAndFires() {
    final MagazineContents loaded =
        MagazineContents.EMPTY
            .pushed(new ItemStack(Items.IRON_NUGGET))
            .pushed(new ItemStack(Items.IRON_NUGGET))
            .pushed(new ItemStack(Items.GOLD_NUGGET));
    assertEquals(3, loaded.count());
    assertFalse(loaded.isEmpty());
    assertEquals(Items.GOLD_NUGGET, loaded.top().getItem());
    final MagazineContents fired = loaded.popped();
    assertEquals(2, fired.count());
    assertEquals(Items.IRON_NUGGET, fired.top().getItem());
    assertTrue(MagazineContents.EMPTY.isEmpty());
    assertEquals(MagazineContents.EMPTY, MagazineContents.EMPTY.popped());
  }

  @Test
  @DisplayName("contents are equal by their rounds")
  void equality() {
    final MagazineContents one = new MagazineContents(List.of(new ItemStack(Items.IRON_NUGGET, 4)));
    final MagazineContents same =
        new MagazineContents(List.of(new ItemStack(Items.IRON_NUGGET, 4)));
    assertEquals(one, same);
    assertEquals(one.hashCode(), same.hashCode());
    assertNotEquals(one, one.popped());
  }

  @Test
  @DisplayName("contents save and load the same")
  void roundTrip() {
    final MagazineContents contents =
        new MagazineContents(
            List.of(new ItemStack(Items.IRON_NUGGET, 4), new ItemStack(Items.GOLD_NUGGET, 1)));
    assertEquals(
        contents,
        MagazineContents.CODEC
            .parse(
                JsonOps.INSTANCE,
                MagazineContents.CODEC.encodeStart(JsonOps.INSTANCE, contents).getOrThrow())
            .getOrThrow());
  }
}
