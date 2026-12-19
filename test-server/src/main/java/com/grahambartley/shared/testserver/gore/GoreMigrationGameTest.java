package com.grahambartley.shared.testserver.gore;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.body.Gash;
import com.grahambartley.shared.gore.body.LimbCondition;
import com.grahambartley.shared.gore.body.LostPart;
import com.grahambartley.shared.gore.body.Regrow;
import com.grahambartley.shared.gore.limb.LimbPenalties;
import com.grahambartley.shared.gore.migration.GoreMigration;
import com.grahambartley.shared.gore.settings.GoreSettings;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.Vec3d;

public final class GoreMigrationGameTest implements FabricGameTest {

  static final int LOAD = 1;
  static final double ONE_LEG_PACE = 0.6;
  static final int BLEED_TICKS = 1200;
  static final int GASH_TICKS = 200;
  static final Regrow REGROW = new Regrow(600, 24000);
  static final String LEGACY_BODY = "\"grahambartley_test_server:body\"";
  static final String MODULE_BODY = "\"grahambartley_gore:body\"";

  private static String lostLeg(final long lostAt) {
    return "{parts:{left_leg:{condition:\"missing\",lost_at:"
        + lostAt
        + "L,bleed_ticks:"
        + BLEED_TICKS
        + "}},last_cut_at:"
        + lostAt
        + "L}";
  }

  private static String regrowingArm(final long lostAt, final long gashedAt) {
    return "{parts:{right_arm:{condition:\"missing\",lost_at:"
        + lostAt
        + "L,bleed_ticks:0,regrow:{left:"
        + REGROW.left()
        + ",total:"
        + REGROW.total()
        + "}}},last_cut_at:"
        + lostAt
        + "L,gash:{opened_at:"
        + gashedAt
        + "L,ticks:"
        + GASH_TICKS
        + "}}";
  }

  private static String oldModifier(final String attribute, final double base, final String id) {
    return "{id:\"minecraft:"
        + attribute
        + "\",base:"
        + base
        + "d,modifiers:[{id:\"grahambartley_test_server:"
        + id
        + "\",amount:-0.4d,operation:\"add_multiplied_total\"}]}";
  }

  private static String savedMob(final String attachments, final String attribute) {
    return "{NoAI:1b,\"fabric:attachments\":{" + attachments + "},attributes:[" + attribute + "]}";
  }

  private static void loadThenCheck(
      final TestContext context, final String nbt, final Consumer<HuskEntity> check) {
    final AtomicReference<HuskEntity> loaded = new AtomicReference<>();
    context.runAtTick(
        LOAD,
        () -> {
          final Vec3d at = context.getAbsolute(Vec3d.ofBottomCenter(GoreKit.VICTIM));
          context.assertEquals(
              GoreKit.run(
                  context,
                  String.format(
                      Locale.ROOT,
                      "summon minecraft:husk %.3f %.3f %.3f %s",
                      at.x,
                      at.y,
                      at.z,
                      nbt)),
              1,
              "the saved husk loads");
          final List<HuskEntity> husks =
              context
                  .getWorld()
                  .getEntitiesByClass(HuskEntity.class, context.getTestBox(), husk -> true);
          context.assertEquals(husks.size(), 1, "the husks in the arena");
          loaded.set(husks.getFirst());
        });
    context.runAtTick(
        LOAD + 1,
        () -> {
          check.accept(loaded.get());
          GoreKit.finish(context);
        });
  }

  private static void expectAdopted(
      final TestContext context, final LivingEntity body, final BodyState expected) {
    context.assertEquals(Bodies.state(body), expected, "the adopted body");
    context.assertTrue(body.getAttached(GoreFixtures.LEGACY_BODY) == null, "the old body is gone");
    for (final var id : GoreFixtures.LEGACY_MODIFIERS) {
      context.assertTrue(
          body.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).getModifier(id) == null
              && body.getAttributeInstance(EntityAttributes.GENERIC_JUMP_STRENGTH).getModifier(id)
                  == null,
          "the old modifier " + id + " is gone");
    }
  }

  private static BodyState lostLegState(final long lostAt) {
    return new BodyState(
        Map.of(
            BodyPart.LEFT_LEG,
            new LostPart(LimbCondition.MISSING, lostAt, BLEED_TICKS, Optional.empty())),
        lostAt);
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreMigrationGameTest.aSavedMobWithNoGashKeepsItsLostLeg",
      tickLimit = 10)
  public void aSavedMobWithNoGashKeepsItsLostLeg(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final long lostAt = context.getWorld().getTime();
    loadThenCheck(
        context,
        savedMob(
            LEGACY_BODY + ":" + lostLeg(lostAt),
            oldModifier("generic.movement_speed", 0.23, "lost_limb_speed")),
        husk -> {
          expectAdopted(context, husk, lostLegState(lostAt));
          GoreKit.expectPace(
              context,
              husk.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              husk.getAttributeBaseValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              ONE_LEG_PACE,
              "the module's own cost slows the leg");
          context.assertTrue(
              husk.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED)
                      .getModifier(LimbPenalties.SLOWER)
                  != null,
              "the module's own modifier is on");
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreMigrationGameTest.aSavedMobKeepsItsGashAndRegrowingArm",
      tickLimit = 10)
  public void aSavedMobKeepsItsGashAndRegrowingArm(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final long now = context.getWorld().getTime();
    final long lostAt = now - 400;
    loadThenCheck(
        context,
        savedMob(
            LEGACY_BODY + ":" + regrowingArm(lostAt, now),
            oldModifier("generic.jump_strength", 0.42, "lost_limb_jump")),
        husk -> {
          expectAdopted(
              context,
              husk,
              new BodyState(
                  Map.of(
                      BodyPart.RIGHT_ARM,
                      new LostPart(LimbCondition.MISSING, lostAt, 0, Optional.of(REGROW))),
                  lostAt,
                  new Gash(now, GASH_TICKS)));
          context.assertEquals(
              husk.getAttributeValue(EntityAttributes.GENERIC_JUMP_STRENGTH),
              husk.getAttributeBaseValue(EntityAttributes.GENERIC_JUMP_STRENGTH),
              "a lost arm leaves the jump whole");
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreMigrationGameTest.aMobWithBothBodiesKeepsTheModulesOwn",
      tickLimit = 10)
  public void aMobWithBothBodiesKeepsTheModulesOwn(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final long now = context.getWorld().getTime();
    loadThenCheck(
        context,
        savedMob(
            MODULE_BODY
                + ":"
                + lostLeg(now)
                + ","
                + LEGACY_BODY
                + ":"
                + regrowingArm(now - 400, now),
            oldModifier("generic.movement_speed", 0.23, "lost_limb_speed")),
        husk -> expectAdopted(context, husk, lostLegState(now)));
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreMigrationGameTest.aSavedPlayerKeepsTheirLostLegOnJoining",
      tickLimit = 10)
  public void aSavedPlayerKeepsTheirLostLegOnJoining(final TestContext context) {
    GoreKit.settings(context, GoreKit.CERTAIN);
    final long lostAt = context.getWorld().getTime();
    final UUID id = UUID.randomUUID();
    final Vec3d at = context.getAbsolute(Vec3d.ofBottomCenter(GoreKit.VICTIM));
    final NbtCompound saved;
    try {
      saved =
          StringNbtReader.parse(
              "{Dimension:\"minecraft:overworld\",Pos:["
                  + at.x
                  + "d,"
                  + at.y
                  + "d,"
                  + at.z
                  + "d],\"fabric:attachments\":{"
                  + LEGACY_BODY
                  + ":"
                  + lostLeg(lostAt)
                  + "},attributes:["
                  + oldModifier("generic.movement_speed", 0.1, "lost_limb_speed")
                  + "]}");
    } catch (final CommandSyntaxException error) {
      throw new IllegalStateException(error);
    }
    NbtHelper.putDataVersion(saved);
    final Path playerData = context.getWorld().getServer().getSavePath(WorldSavePath.PLAYERDATA);
    try {
      Files.createDirectories(playerData);
      NbtIo.writeCompressed(saved, playerData.resolve(id + ".dat"));
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(GoreKit.VICTIM).withId(id));
    context.runAtTick(
        LOAD,
        () -> {
          expectAdopted(context, player, lostLegState(lostAt));
          GoreKit.expectPace(
              context,
              player.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              player.getAttributeBaseValue(EntityAttributes.GENERIC_MOVEMENT_SPEED),
              ONE_LEG_PACE,
              "the module's own cost slows the leg");
          GoreKit.finish(context, player);
        });
  }

  @GameTest(
      templateName = GoreKit.ARENA,
      batchId = "GoreMigrationGameTest.oldSettingsAreReadOnceAndTheModulesFileWinsAfter",
      tickLimit = 10)
  public void oldSettingsAreReadOnceAndTheModulesFileWinsAfter(final TestContext context) {
    final Path world;
    try {
      world = Files.createTempDirectory("gore-settings");
      final Path old = world.resolve(GoreFixtures.LEGACY_SETTINGS);
      Files.createDirectories(old.getParent());
      Files.writeString(
          old,
          "{\""
              + GoreFixtures.LEGACY_SECTION
              + "\":{\"enabled\":false,\"playersMaimed\":false,"
              + "\"severChance\":40,\"strongBlow\":20,\"massiveBlow\":60,\"badlyHurt\":30,"
              + "\"humanBleedSeconds\":90,\"bleedPulseSeconds\":5}}",
          StandardCharsets.UTF_8);
      final GoreSettings adopted = GoreSettingsStore.load(world, GoreMigration.legacySettings());
      context.assertEquals(
          adopted,
          new GoreSettings(false, false, 40, 20, 60, 30, 90, 5),
          "the old settings are read");
      context.assertTrue(
          Files.exists(GoreSettingsStore.file(world)), "the module writes its own file");
      Files.writeString(
          old,
          "{\"" + GoreFixtures.LEGACY_SECTION + "\":{\"severChance\":99}}",
          StandardCharsets.UTF_8);
      context.assertEquals(
          GoreSettingsStore.load(world, GoreMigration.legacySettings()),
          adopted,
          "the module's own file wins once it exists");
      try (Stream<Path> files = Files.walk(world)) {
        for (final Path file : files.sorted(Comparator.reverseOrder()).toList()) {
          Files.delete(file);
        }
      }
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    GoreKit.finish(context);
  }
}
