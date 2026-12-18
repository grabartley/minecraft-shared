package com.grahambartley.shared.gore.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.MinecraftBootstrapExtension;
import java.util.stream.Stream;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GoreParticlesTest {

  static Stream<Arguments> particles() {
    return Stream.of(
        Arguments.of(GoreParticles.DROP, "blood_drop"),
        Arguments.of(GoreParticles.SPLAT, "blood_splat"));
  }

  @ParameterizedTest(name = "{1}")
  @MethodSource("particles")
  @DisplayName("each blood particle is registered under the module's namespace and its own name")
  void registered(final SimpleParticleType type, final String path) {
    assertEquals(Identifier.of("grahambartley_gore", path), Registries.PARTICLE_TYPE.getId(type));
  }
}
