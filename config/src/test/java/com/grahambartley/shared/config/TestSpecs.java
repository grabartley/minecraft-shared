package com.grahambartley.shared.config;

import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.List;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class TestSpecs {

  public enum Mode {
    OWNER_ONLY,
    EVERYONE
  }

  public final DeclaredSetting<Boolean> enabled = DeclaredSetting.bool("enabled", true);
  public final DeclaredSetting<Integer> delay =
      DeclaredSetting.integer("delay", 40, 1, 600).unit(SettingUnit.TICKS);
  public final DeclaredSetting<Integer> low = DeclaredSetting.integer("low", 2, 0, 10);
  public final DeclaredSetting<Integer> high =
      DeclaredSetting.integer("high", 8, 0, 10)
          .rule(values -> values.get(this.low) <= values.get(this.high), "test.reason.order");
  public final DeclaredSetting<Double> chance =
      DeclaredSetting.decimal("chance", 90.0, 0.0, 100.0, 0.5).unit(SettingUnit.PERCENT);
  public final DeclaredSetting<Mode> mode = DeclaredSetting.choice("mode", Mode.OWNER_ONLY);
  public final DeclaredSetting<List<Identifier>> items =
      DeclaredSetting.identifierList(
          "items", RegistryKeys.ITEM, List.of(Identifier.ofVanilla("torch")));
  public final DeclaredSetting<Boolean> secret = DeclaredSetting.bool("secret", false).hidden();
  public final DeclaredSetting<Integer> radius =
      DeclaredSetting.integer("radius", 16, 1, 10000).unit(SettingUnit.BLOCKS).restartRequired();
  public final DeclaredSetting<Boolean> particles = DeclaredSetting.bool("particles", true);
  public final DeclaredSetting<Double> volume =
      DeclaredSetting.decimal("volume", 1.0, 0.0, 2.0, 0.1);
  public final DeclaredSpec spec;

  public TestSpecs() {
    this("test_mod");
  }

  public TestSpecs(final String modId) {
    this.spec =
        DeclaredSpec.builder(modId)
            .section("general", enabled, delay, low, high, chance, mode, items, secret)
            .section("world", radius)
            .clientSection("visuals", particles, volume)
            .build();
  }
}
