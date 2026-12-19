package com.grahambartley.shared.controls.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.controls.FakeSituation;
import java.util.Optional;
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
  }
}
