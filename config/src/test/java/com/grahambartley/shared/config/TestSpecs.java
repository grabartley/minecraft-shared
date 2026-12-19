package com.grahambartley.shared.config;

import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.spec.SettingUnit;
import java.util.List;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class TestSpecs {

  public enum Mode {
    OWNER_ONLY,
    EVERYONE
  }

  public final Setting<Boolean> enabled = Setting.bool("enabled", true);
  public final Setting<Integer> delay =
      Setting.integer("delay", 40, 1, 600).unit(SettingUnit.TICKS);
  public final Setting<Integer> low = Setting.integer("low", 2, 0, 10);
  public final Setting<Integer> high =
      Setting.integer("high", 8, 0, 10)
          .rule(values -> values.get(this.low) <= values.get(this.high), "test.reason.order");
  public final Setting<Double> chance =
      Setting.decimal("chance", 90.0, 0.0, 100.0, 0.5).unit(SettingUnit.PERCENT);
  public final Setting<Mode> mode = Setting.choice("mode", Mode.OWNER_ONLY);
  public final Setting<List<Identifier>> items =
      Setting.identifierList("items", RegistryKeys.ITEM, List.of(Identifier.ofVanilla("torch")));
  public final Setting<Boolean> secret = Setting.bool("secret", false).hidden();
  public final Setting<Integer> radius =
      Setting.integer("radius", 16, 1, 10000).unit(SettingUnit.BLOCKS).restartRequired();
  public final Setting<Boolean> particles = Setting.bool("particles", true);
  public final Setting<Double> volume = Setting.decimal("volume", 1.0, 0.0, 2.0, 0.1);
  public final ConfigSpec spec;

  public TestSpecs() {
    this("test_mod");
  }

  public TestSpecs(final String modId) {
    this.spec =
        ConfigSpec.builder(modId)
            .section("general", enabled, delay, low, high, chance, mode, items, secret)
            .section("world", radius)
            .clientSection("visuals", particles, volume)
            .build();
  }
}
