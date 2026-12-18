package com.grahambartley.shared.guns.state;

import com.grahambartley.shared.guns.data.LegacySettings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class GunMigration {

  private static final List<ComponentType<LegacyGunState>> COMPONENTS = new ArrayList<>();
  private static final List<LegacySettings> SETTINGS = new ArrayList<>();

  private GunMigration() {}

  public static synchronized ComponentType<LegacyGunState> adoptComponent(final Identifier id) {
    final ComponentType<?> existing = Registries.DATA_COMPONENT_TYPE.get(id);
    if (existing != null) {
      throw new IllegalStateException(id + " is already a registered component");
    }
    final ComponentType<LegacyGunState> type =
        Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            id,
            ComponentType.<LegacyGunState>builder()
                .codec(LegacyGunState.CODEC)
                .packetCodec(LegacyGunState.PACKET_CODEC)
                .build());
    COMPONENTS.add(type);
    return type;
  }

  public static synchronized void adoptSettings(final LegacySettings settings) {
    SETTINGS.add(settings);
  }

  public static synchronized List<ComponentType<LegacyGunState>> legacyComponents() {
    return List.copyOf(COMPONENTS);
  }

  public static synchronized List<LegacySettings> legacySettings() {
    return List.copyOf(SETTINGS);
  }
}
