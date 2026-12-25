package com.grahambartley.shared.skills.power;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.skills.api.PowerAim;
import com.grahambartley.shared.skills.api.PowerRefusal;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;

@ExtendWith(MinecraftBootstrapExtension.class)
class PowerCastingTest {

  private final List<String> asked = new ArrayList<>();

  private Supplier<Optional<PowerRefusal>> check(final String name, final boolean refuses) {
    return () -> {
      asked.add(name);
      return refuses ? Optional.of(new PowerRefusal(id(name))) : Optional.empty();
    };
  }

  @Test
  @DisplayName("Checks are asked in order, and none after the first that refuses")
  void inOrder() {
    assertEquals(
        Optional.of(new PowerRefusal(id("second"))),
        PowerCasting.first(
            Stream.of(check("first", false), check("second", true), check("third", true))));
    assertEquals(List.of("first", "second"), asked);
  }

  @Test
  @DisplayName("Nothing is refused when no check refuses")
  void allPass() {
    assertEquals(
        Optional.empty(), PowerCasting.first(Stream.of(check("a", false), check("b", false))));
    assertEquals(Optional.empty(), PowerCasting.refusal(List.of(PowerAim.ready(() -> {}))));
  }

  @Test
  @DisplayName("One effect that cannot be used stops the whole power")
  void oneEffect() {
    assertEquals(
        Optional.of(PowerRefusal.BUSY),
        PowerCasting.refusal(
            List.of(PowerAim.ready(() -> {}), PowerAim.refused(PowerRefusal.BUSY))));
  }

  @Test
  @DisplayName("Only a living player who is not a spectator can act")
  void ableToAct() {
    final ServerPlayerEntity player = Mockito.mock(ServerPlayerEntity.class);
    assertEquals(Optional.of(PowerRefusal.DEAD), PowerCasting.ableToAct(player));
    Mockito.when(player.isAlive()).thenReturn(true);
    assertEquals(Optional.empty(), PowerCasting.ableToAct(player));
    Mockito.when(player.isSpectator()).thenReturn(true);
    assertEquals(Optional.of(PowerRefusal.SPECTATOR), PowerCasting.ableToAct(player));
  }
}
