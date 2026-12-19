package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.Situation;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.guns.item.GunItem;
import java.util.Optional;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReloadKeyTest {

  @Test
  @DisplayName("the reload key applies while a gun item is held, the same items reload acts on")
  void holdingGun() {
    assertEquals(Conditions.holdingItem(GunItem.class), ReloadKey.HOLDING_GUN);
    assertTrue(ReloadKey.HOLDING_GUN.holds(holding(GunItem.class)));
    assertTrue(ReloadKey.HOLDING_GUN.holds(holding(Shotgun.class)));
    assertFalse(ReloadKey.HOLDING_GUN.holds(holding(CrossbowItem.class)));
    assertFalse(ReloadKey.HOLDING_GUN.holds(holding(Item.class)));
  }

  private abstract static class Shotgun extends GunItem {
    Shotgun(final Identifier gun, final Settings settings) {
      super(gun, settings);
    }
  }

  private static Situation holding(final Class<? extends Item> held) {
    return new Situation() {
      @Override
      public boolean inWorld() {
        return true;
      }

      @Override
      public Optional<Class<?>> screen() {
        return Optional.empty();
      }

      @Override
      public boolean holding(final TagKey<Item> tag) {
        return false;
      }

      @Override
      public boolean holdingItem(final Class<? extends Item> type) {
        return type.isAssignableFrom(held);
      }
    };
  }
}
