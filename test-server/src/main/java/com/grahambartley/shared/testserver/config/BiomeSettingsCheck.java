package com.grahambartley.shared.testserver.config;

import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.world.WorldConfigs;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.util.Identifier;

final class BiomeSettingsCheck {

  private static final AtomicReference<Boolean> OPEN_DURING_BIOMES = new AtomicReference<>();

  private BiomeSettingsCheck() {}

  static void register() {
    BiomeModifications.create(Identifier.of(ConfigFixtures.MOD_ID, "world_settings_check"))
        .add(
            ModificationPhase.ADDITIONS,
            BiomeSelectors.all(),
            context ->
                OPEN_DURING_BIOMES.compareAndSet(
                    null, WorldConfigs.store(Declared.spec(ConfigFixtures.SPEC)).isPresent()));
  }

  static Optional<Boolean> openDuringBiomes() {
    return Optional.ofNullable(OPEN_DURING_BIOMES.get());
  }
}
