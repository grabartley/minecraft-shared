package com.grahambartley.shared.controls.client.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.controls.impl.FakeSituation;
import java.util.Optional;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.item.SwordItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientSituationTest {

  @Test
  @DisplayName("with no client running, nothing holds")
  void noClient() {
    final ClientSituation situation = new ClientSituation(null);
    assertFalse(situation.inWorld());
    assertEquals(Optional.empty(), situation.screen());
    assertFalse(situation.holding(FakeSituation.GUNS));
    assertFalse(situation.holdingItem(SwordItem.class));
  }

  @Test
  @DisplayName("the world gets keys with no screen open, as in vanilla")
  void noScreen() {
    assertTrue(ClientSituation.worldGetsKeys(null));
  }

  @Test
  @DisplayName("the world gets keys behind a pause screen that shows no menu, as in vanilla")
  void hiddenPauseMenu() {
    assertTrue(ClientSituation.worldGetsKeys(new GameMenuScreen(false)));
    assertFalse(ClientSituation.worldGetsKeys(new GameMenuScreen(true)));
  }
}
