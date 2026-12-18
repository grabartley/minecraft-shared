package com.grahambartley.shared.testserver.gore;

import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.migration.GoreMigration;
import com.grahambartley.shared.gore.spray.Spray;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;

public final class GoreFixtures implements ModInitializer {

  public static final String MOD_ID = "grahambartley_test_server";
  public static final String STAGGERED = MOD_ID + ".staggered";
  public static final String LEGACY_SETTINGS = MOD_ID + "/server-config.json";
  public static final String LEGACY_SECTION = "dismemberment";

  public static final List<Identifier> LEGACY_MODIFIERS =
      List.of(
          id("lost_limb_speed"),
          id("lost_limb_jump"),
          id("lost_limb_attack_speed"),
          id("lost_limb_reach"),
          id("lost_limb_step"));

  public static final AttachmentType<BodyState> LEGACY_BODY =
      GoreMigration.adoptBody(id("body"), LEGACY_MODIFIERS);

  private static final Map<UUID, Integer> BLOWS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<Optional<Spray>>> SPRAYS = new ConcurrentHashMap<>();

  @Override
  public void onInitialize() {
    GoreMigration.adoptSettings(
        LEGACY_SETTINGS,
        LEGACY_SECTION,
        Map.of(
            "enabled", "enabled",
            "playersMaimed", "playersMaimed",
            "severChance", "severChance",
            "strongBlow", "strongBlow",
            "massiveBlow", "massiveBlow",
            "badlyHurt", "badlyHurt",
            "humanBleedSeconds", "bleedSeconds",
            "bleedPulseSeconds", "bleedPulseSeconds"));
    GoreEvents.STAGGERED.register(entity -> entity.getCommandTags().contains(STAGGERED));
    GoreEvents.BLOW.register(
        (victim, source, blow) -> {
          BLOWS.merge(victim.getUuid(), 1, Integer::sum);
          return blow;
        });
    GoreEvents.SPRAY.register(
        (victim, source, spray) -> {
          SPRAYS.computeIfAbsent(victim.getUuid(), unused -> new ArrayList<>()).add(spray);
          return spray;
        });
  }

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }

  public static int blows(final Entity victim) {
    return BLOWS.getOrDefault(victim.getUuid(), 0);
  }

  public static List<Optional<Spray>> sprays(final Entity victim) {
    return List.copyOf(SPRAYS.getOrDefault(victim.getUuid(), List.of()));
  }
}
