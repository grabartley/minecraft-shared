package com.grahambartley.shared.skills.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class PowerAimTest {

  @Test
  @DisplayName("A found target is ready and gets the effect only when it runs")
  void found() {
    final List<String> hit = new ArrayList<>();
    final PowerAim aim = PowerAim.at(Optional.of("husk"), PowerRefusal.BUSY, hit::add);
    assertTrue(aim.isReady());
    assertEquals(List.of(), hit);
    aim.run();
    assertEquals(List.of("husk"), hit);
  }

  @Test
  @DisplayName("No target is refused with the reason given, and cannot run")
  void missing() {
    final PowerAim aim = PowerAim.at(Optional.empty(), PowerRefusal.BUSY, target -> {});
    assertFalse(aim.isReady());
    assertEquals(Optional.of(PowerRefusal.BUSY), aim.refusal());
    assertThrows(IllegalStateException.class, aim::run);
  }

  @Test
  @DisplayName("A choice waits for the second use, and cannot run")
  void choice() {
    final PowerAim aim = PowerAim.choose("husk", Text.literal("where?"));
    assertFalse(aim.isReady());
    assertEquals(Optional.of("husk"), aim.choice());
    assertEquals(Optional.of(Text.literal("where?")), aim.prompt());
    assertThrows(IllegalStateException.class, aim::run);
  }
}
