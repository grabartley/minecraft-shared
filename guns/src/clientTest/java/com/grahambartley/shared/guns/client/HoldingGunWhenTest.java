package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.impl.ClientSituation;
import com.grahambartley.shared.controls.impl.Candidate;
import com.grahambartley.shared.controls.impl.KeyChoice;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestItems;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class HoldingGunWhenTest {

  @ParameterizedTest(name = "gun held {0}, also {1}: {2}")
  @CsvSource({"true, true, true", "true, false, false", "false, true, false"})
  @DisplayName("holds with a gun in either hand while the rest holds too")
  void holds(final boolean gun, final boolean also, final boolean applies) {
    final ItemStack off = gun ? new ItemStack(TestItems.PISTOL) : ItemStack.EMPTY;
    assertEquals(
        applies,
        new HoldingGunWhen(() -> also)
            .holds(new ClientSituation(true, null, List.of(ItemStack.EMPTY, off))));
  }

  @Test
  @DisplayName("implies a gun in either hand but not in the main hand")
  void implies() {
    final HoldingGunWhen condition = new HoldingGunWhen(() -> true);
    assertTrue(condition.implies(condition));
    assertTrue(condition.implies(GunKeys.HOLDING_GUN));
    assertFalse(condition.implies(GunKeys.GUN_IN_MAIN_HAND));
  }

  @ParameterizedTest(name = "the rest holds: {0}, {1} gets the key")
  @CsvSource({"true, power", "false, reload"})
  @DisplayName("a key with it beats the reload key only while the rest holds")
  void beatsReload(final boolean also, final String chosen) {
    final List<Candidate<String>> onKey =
        List.of(
            new Candidate<>("power", Set.of(Conditions.inWorld(), new HoldingGunWhen(() -> also))),
            new Candidate<>("reload", GunKeys.CONDITIONS));
    assertEquals(
        Optional.of(chosen),
        KeyChoice.choose(
            onKey,
            new ClientSituation(
                true, null, List.of(new ItemStack(TestItems.PISTOL), ItemStack.EMPTY)),
            null));
  }
}
