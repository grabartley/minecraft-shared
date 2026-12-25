package com.grahambartley.shared.guns.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class LightSwitchTest {

  private static ItemStack gun(final boolean on) {
    final ItemStack gun = new ItemStack(Items.STICK);
    LightSwitch.set(gun, on);
    return gun;
  }

  @Test
  @DisplayName("a gun's light starts off, turns on and turns off again")
  void set() {
    final ItemStack gun = new ItemStack(Items.STICK);
    assertEquals(false, LightSwitch.on(gun));
    LightSwitch.set(gun, true);
    assertEquals(true, LightSwitch.on(gun));
    LightSwitch.set(gun, false);
    assertEquals(false, LightSwitch.on(gun));
  }

  @ParameterizedTest(name = "{0} becomes {1}")
  @CsvSource({
    "false, true",
    "true, false",
    "false false, true true",
    "true false, false false",
    "false true, false false",
    "true true, false false"
  })
  @DisplayName("the switch turns every held light off if any is on, and on if none is")
  void flip(final String before, final String after) {
    final List<ItemStack> guns = flags(before).map(LightSwitchTest::gun).toList();
    LightSwitch.flip(guns);
    assertEquals(flags(after).toList(), guns.stream().map(LightSwitch::on).toList());
  }

  private static Stream<Boolean> flags(final String words) {
    return Arrays.stream(words.split(" ")).map(Boolean::valueOf);
  }
}
