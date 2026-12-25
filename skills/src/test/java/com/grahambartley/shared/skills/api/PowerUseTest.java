package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;

@ExtendWith(MinecraftBootstrapExtension.class)
class PowerUseTest {

  @Test
  @DisplayName("A use keeps who, what, which way and what was chosen first")
  void parts() {
    final LivingEntity user = Mockito.mock(LivingEntity.class);
    final Power power = TestEffect.power("");
    final PowerUse plain = PowerUse.by(user, id("power"), power);
    final PowerUse use = plain.withChoice("husk").withHeading(PowerHeading.LEFT);
    assertSame(user, use.user());
    assertSame(power, use.power());
    assertEquals(id("power"), use.skillId());
    assertEquals(PowerHeading.LEFT, use.heading());
    assertEquals(Optional.of("husk"), use.choice(String.class));
    assertEquals(Optional.empty(), use.choice(Integer.class));
    assertEquals(PowerHeading.NONE, plain.heading());
    assertEquals(Optional.empty(), plain.choice(Object.class));
  }
}
