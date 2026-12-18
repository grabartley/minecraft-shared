package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.settings.GunSettingsStore;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.AfterBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;

public final class GunSettingsGameTest implements FabricGameTest {

  static final String BATCH = "gun-settings";
  static final double FIXTURE_DAMAGE = 10.0;
  static final double SET_DAMAGE = 12.0;

  @AfterBatch(batchId = BATCH)
  public void forgetSettings(final ServerWorld world) {
    GunDefinitions.overrides(GunOverrides.NONE);
    GunSettingsStore.save(world.getServer(), GunOverrides.NONE);
  }

  private static Identifier revolver() {
    return Registries.ITEM.getId(GunFixtures.REVOLVER);
  }

  private static double damage() {
    return GunDefinitions.server().gun(revolver()).orElseThrow().stats().get(GunStat.DAMAGE);
  }

  private static Map<GunStat, Double> saved(final MinecraftServer server) {
    return GunSettingsStore.load(
            server.getSavePath(WorldSavePath.ROOT), GunDefinitions.loaded(), List.of())
        .guns()
        .getOrDefault(revolver(), Map.of());
  }

  private static void run(final MinecraftServer server, final String command) {
    server.getCommandManager().executeWithPrefix(server.getCommandSource(), command);
  }

  @GameTest(templateName = GunKit.ARENA, batchId = BATCH, tickLimit = 5)
  public void anOperatorSetsAndResetsAGunStatAndItIsSaved(final TestContext context) {
    final MinecraftServer server = context.getWorld().getServer();
    context.assertEquals(damage(), FIXTURE_DAMAGE, "the revolver's damage from its data");
    run(server, "guns settings set " + revolver() + " damage " + SET_DAMAGE);
    context.assertEquals(damage(), SET_DAMAGE, "the revolver's damage after the set command");
    context.assertEquals(saved(server).get(GunStat.DAMAGE), SET_DAMAGE, "the saved damage");
    run(server, "guns settings reset " + revolver());
    context.assertEquals(damage(), FIXTURE_DAMAGE, "the revolver's damage after a reset");
    context.assertTrue(saved(server).isEmpty(), "nothing is saved for the revolver after a reset");
    context.complete();
  }
}
