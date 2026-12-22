package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.impl.Specificity;
import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.api.GunItem;
import java.util.Set;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class InteractKeyTest {

  @Test
  @DisplayName("the interact key beats a binding that needs a gun in either hand")
  void beatsEitherHand() {
    assertTrue(Specificity.moreSpecific(InteractKey.CONDITIONS, GunKeys.CONDITIONS));
  }

  @Test
  @DisplayName("a mod's binding for its own gun in the main hand beats the interact key")
  void losesToAModsOwnGun() {
    assertTrue(
        Specificity.moreSpecific(
            Set.of(Conditions.inWorld(), Conditions.holdingInMainHand(ModGun.class)),
            InteractKey.CONDITIONS));
    assertFalse(
        Specificity.tie(
            Set.of(Conditions.inWorld(), Conditions.holdingInMainHand(ModGun.class)),
            InteractKey.CONDITIONS));
  }

  private static final class ModGun extends GunItem {

    private ModGun(final Identifier gun, final Settings settings) {
      super(gun, settings);
    }
  }
}
