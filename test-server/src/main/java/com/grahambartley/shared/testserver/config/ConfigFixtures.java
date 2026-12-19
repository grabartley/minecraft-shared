package com.grahambartley.shared.testserver.config;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.spec.SettingUnit;
import com.grahambartley.shared.config.world.WorldConfigs;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ConfigFixtures implements ModInitializer {

  public static final String MOD_ID = "grahambartley_test_server";

  public enum Access {
    OWNER_ONLY,
    EVERYONE
  }

  public static final Setting<Boolean> ENABLED = Setting.bool("enabled", true);
  public static final Setting<Integer> DELAY =
      Setting.integer("delay", 40, 1, 600).unit(SettingUnit.TICKS);
  public static final Setting<Integer> RADIUS =
      Setting.integer("radius", 16, 1, 64).unit(SettingUnit.BLOCKS);
  public static final Setting<Double> CHANCE =
      Setting.decimal("chance", 90.0, 0.0, 100.0, 5.0).unit(SettingUnit.PERCENT);
  public static final Setting<Access> ACCESS = Setting.choice("access", Access.OWNER_ONLY);
  public static final Setting<List<Identifier>> ITEMS =
      Setting.identifierList("items", RegistryKeys.ITEM, List.of(Identifier.ofVanilla("torch")));
  public static final Setting<Boolean> PARTICLES = Setting.bool("particles", true);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(MOD_ID)
          .section("general", ENABLED, DELAY, RADIUS, CHANCE, ACCESS, ITEMS)
          .clientSection("visuals", PARTICLES)
          .build();

  private static final AtomicReference<Boolean> OPEN_DURING_BIOMES = new AtomicReference<>();

  public static Optional<Boolean> openDuringBiomes() {
    return Optional.ofNullable(OPEN_DURING_BIOMES.get());
  }

  @Override
  public void onInitialize() {
    ConfigRegistry.register(SPEC);
    BiomeModifications.create(Identifier.of(MOD_ID, "world_settings_check"))
        .add(
            ModificationPhase.ADDITIONS,
            BiomeSelectors.all(),
            context ->
                OPEN_DURING_BIOMES.compareAndSet(null, WorldConfigs.store(SPEC).isPresent()));
  }
}
