package com.grahambartley.shared.testserver.config;

import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ConfigFixtures implements ModInitializer {

  public static final String MOD_ID = "gb_test_server";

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
  public static final Setting<Map<Identifier, Boolean>> BLOCKS =
      Setting.identifierFlags(
          "blocks", RegistryKeys.BLOCK, Map.of(Identifier.ofVanilla("barrel"), false));
  public static final Setting<List<Identifier>> ENCHANTMENTS =
      Setting.identifierAllowList("enchantments", RegistryKeys.ENCHANTMENT, List.of());
  public static final Setting<Integer> NIGHT_DELAY =
      Setting.integer("respawnDays.night", 3, 1, Integer.MAX_VALUE).unit(SettingUnit.DAYS);
  public static final Setting<Boolean> PARTICLES = Setting.bool("particles", true);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(MOD_ID)
          .section(
              "general",
              ENABLED,
              DELAY,
              RADIUS,
              CHANCE,
              ACCESS,
              ITEMS,
              BLOCKS,
              ENCHANTMENTS,
              NIGHT_DELAY)
          .clientSection("visuals", PARTICLES)
          .build();

  public static final Setting<Integer> PACE =
      Setting.integer("pace", 20, 2, 40).unit(SettingUnit.TICKS);
  public static final Setting<String> STATION = Setting.runtimeChoice("station");
  public static final Setting<String> SPEAKER = Setting.runtimeChoice("speaker");

  public static final ConfigSpec KEYS_SPEC =
      ConfigSpec.builder("gb_test_keys")
          .section("radio", PACE, STATION)
          .clientSection("sound", SPEAKER)
          .commandGroup("config")
          .commandLayout(CommandLayout.KEYS)
          .clientCommandGroup("config")
          .clientCommandLayout(CommandLayout.KEYS)
          .build();

  @Override
  public void onInitialize() {
    SPEC.register();
    KEYS_SPEC.register();
    BiomeSettingsCheck.register();
  }
}
