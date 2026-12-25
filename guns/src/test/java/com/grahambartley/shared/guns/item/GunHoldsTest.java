package com.grahambartley.shared.guns.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunHoldsTest {

  private static ArmorStandEntity holder() {
    return new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  }

  @Test
  @DisplayName("a holder holds nothing until told what they hold")
  void holdsNothing() {
    assertEquals(Optional.empty(), GunHolds.of(holder()));
  }

  @Test
  @DisplayName("the latest hold replaces the one before")
  void latestHoldWins() {
    final ArmorStandEntity holder = holder();
    GunHolds.hold(holder, GunHolds.Hold.TRIGGER);
    GunHolds.hold(holder, GunHolds.Hold.RELOAD);
    assertTrue(GunHolds.is(holder, GunHolds.Hold.RELOAD));
    assertFalse(GunHolds.is(holder, GunHolds.Hold.TRIGGER));
  }

  @Test
  @DisplayName("each holder has their own hold")
  void holdsArePerHolder() {
    final ArmorStandEntity first = holder();
    final ArmorStandEntity second = holder();
    GunHolds.hold(first, GunHolds.Hold.CLEAN);
    assertEquals(Optional.empty(), GunHolds.of(second));
  }

  @Test
  @DisplayName("a singleplayer client and server player share an id but not a hold")
  void sameIdIsNotTheSameHolder() {
    final ArmorStandEntity server = holder();
    final ArmorStandEntity client = holder();
    client.setId(server.getId());
    assertEquals(server, client);
    GunHolds.hold(server, GunHolds.Hold.RELOAD);
    GunHolds.hold(client, GunHolds.Hold.RELOAD);
    GunHolds.release(client);
    assertTrue(GunHolds.is(server, GunHolds.Hold.RELOAD));
  }

  @Test
  @DisplayName("letting go clears the hold")
  void release() {
    final ArmorStandEntity holder = holder();
    GunHolds.hold(holder, GunHolds.Hold.AUTOMATIC);
    GunHolds.release(holder);
    assertEquals(Optional.empty(), GunHolds.of(holder));
  }
}
