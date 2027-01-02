package com.grahambartley.shared.testserver.datafiles;

import com.grahambartley.shared.datafiles.api.DataFields;
import com.grahambartley.shared.datafiles.api.DataFolder;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.MinecraftServer;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import org.apache.commons.io.FileUtils;

public final class DataFolderGameTest implements FabricGameTest {

  private static final String MOD_ID = "gb_test_server";
  private static final Identifier KITCHEN = Identifier.of(MOD_ID, "kitchen");
  private static final DataFolder<Integer> DIALS =
      new DataFolder<>(
              Identifier.of(MOD_ID, "dials"),
              "dial",
              DataFields.required("turns", Codec.INT).codec())
          .register();
  private static final String PACK = "dials_changed";

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "dataFolderReload", tickLimit = 1200)
  public void aReloadReadsAChangedFileAndSkipsABrokenOne(final TestContext context) {
    context.assertTrue(
        DIALS.all().equals(Map.of(KITCHEN, 3)),
        "Only the good dial should load, but these did: " + DIALS.all());
    final MinecraftServer server = context.getWorld().getServer();
    final List<String> before = List.copyOf(server.getDataPackManager().getEnabledIds());
    final Path pack = server.getSavePath(WorldSavePath.DATAPACKS).resolve(PACK);
    writePack(pack);
    server.getDataPackManager().scanPacks();
    final List<String> changed = new ArrayList<>(before);
    changed.add("file/" + PACK);
    server
        .reloadResources(changed)
        .thenRunAsync(() -> checkChanged(context), server)
        .whenComplete((done, error) -> restore(context, before, pack, error));
  }

  private static void checkChanged(final TestContext context) {
    context.assertTrue(
        DIALS.all().equals(Map.of(KITCHEN, 8)),
        "The reload should read the changed dial, but these loaded: " + DIALS.all());
  }

  private static void restore(
      final TestContext context,
      final List<String> packs,
      final Path pack,
      final Throwable problem) {
    final MinecraftServer server = context.getWorld().getServer();
    server
        .reloadResources(packs)
        .whenCompleteAsync(
            (done, failure) -> {
              FileUtils.deleteQuietly(pack.toFile());
              context.addInstantFinalTask(
                  () -> {
                    context.assertTrue(problem == null, "The changed pack failed: " + problem);
                    context.assertTrue(failure == null, "The packs did not go back: " + failure);
                  });
            },
            server);
  }

  private static void writePack(final Path pack) {
    try {
      final Path dials = Files.createDirectories(pack.resolve("data/" + MOD_ID + "/dials"));
      Files.writeString(
          pack.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":48,\"description\":\"\"}}");
      Files.writeString(dials.resolve("kitchen.json"), "{\"turns\": 8}");
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
  }
}
