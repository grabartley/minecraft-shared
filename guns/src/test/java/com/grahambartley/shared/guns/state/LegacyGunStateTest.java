package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.serialization.JsonOps;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class LegacyGunStateTest {

  @ParameterizedTest(name = "steps {0}: progress {1}")
  @CsvSource({"0, 0", "1, 1", "2, 2", "3, 0"})
  @DisplayName("an old gun keeps its powder, ball, fouling and sparks, and a finished reload ends")
  void moved(final int steps, final int progress) {
    final GunState moved =
        new LegacyGunState(14, new ItemStack(Items.IRON_NUGGET), steps, 7, 3).moved();
    assertEquals(14, moved.charge());
    assertEquals(Items.IRON_NUGGET, moved.chamber().getItem());
    assertEquals(progress, moved.progress());
    assertEquals(7, moved.wear());
    assertEquals(3, moved.sparks());
  }

  @Test
  @DisplayName("the old saved shape still reads")
  void readsOldShape() {
    final LegacyGunState state =
        LegacyGunState.CODEC
            .parse(
                JsonOps.INSTANCE,
                JsonParser.parseString(
                    "{\"powder\": 20, \"round\": {\"id\": \"minecraft:iron_nugget\", \"count\": 1},"
                        + " \"steps\": 3, \"fouling\": 2, \"sparks\": 9}"))
            .getOrThrow();
    assertEquals(new LegacyGunState(20, new ItemStack(Items.IRON_NUGGET), 3, 2, 9), state);
  }

  @Test
  @DisplayName("old states are equal by value")
  void equality() {
    final LegacyGunState one = new LegacyGunState(1, new ItemStack(Items.IRON_NUGGET), 2, 3, 4);
    final LegacyGunState same = new LegacyGunState(1, new ItemStack(Items.IRON_NUGGET), 2, 3, 4);
    assertEquals(one, same);
    assertEquals(one.hashCode(), same.hashCode());
    assertNotEquals(one, new LegacyGunState(1, ItemStack.EMPTY, 2, 3, 4));
  }
}
