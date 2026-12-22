package com.grahambartley.shared.guns.state;

import com.grahambartley.shared.guns.api.LegacySettings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class Adoptions {

  private static final List<ComponentType<LegacyGunState>> COMPONENTS = new ArrayList<>();
  private static final List<LegacySettings> SETTINGS = new ArrayList<>();

  private Adoptions() {}

  public static synchronized void component(final Identifier id) {
    if (Registries.DATA_COMPONENT_TYPE.get(id) != null) {
      throw new IllegalStateException(id + " is already a registered component");
    }
    COMPONENTS.add(
        Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            id,
            ComponentType.<LegacyGunState>builder()
                .codec(LegacyGunState.CODEC)
                .packetCodec(LegacyGunState.PACKET_CODEC)
                .build()));
  }

  public static synchronized void settings(final LegacySettings settings) {
    SETTINGS.add(settings);
  }

  public static synchronized List<ComponentType<LegacyGunState>> components() {
    return List.copyOf(COMPONENTS);
  }

  public static synchronized List<LegacySettings> settings() {
    return List.copyOf(SETTINGS);
  }
}
