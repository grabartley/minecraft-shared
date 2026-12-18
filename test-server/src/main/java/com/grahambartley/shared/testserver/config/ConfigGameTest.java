package com.grahambartley.shared.testserver.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.network.ConfigEditPayload;
import com.grahambartley.shared.config.network.ConfigNetworking;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValues;
import com.grahambartley.shared.config.spec.ConfigLangCheck;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.world.WorldConfigs;
import com.grahambartley.shared.config.world.WorldEditor;
import com.grahambartley.shared.testserver.TestPlayers;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

public final class ConfigGameTest implements FabricGameTest {

  private static final String SCREEN_EDIT = "ConfigGameTest.aScreenEditSavesSyncsAndReplies";
  private static final String COMMAND_EDIT = "ConfigGameTest.aCommandEditSavesSyncsAndAnnounces";
  private static final String SAME_REFUSAL = "ConfigGameTest.aBadValueIsRefusedTheSameBothWays";
  private static final String READ_ONLY = "ConfigGameTest.aPlayerWhoIsNotAnOperatorCannotEdit";
  private static final String LANG = "ConfigGameTest.theFixtureLangHasEveryKey";
  private static final BlockPos STAND = new BlockPos(0, 1, 0);
  private static final int REQUEST = 7;

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = COMMAND_EDIT)
  public void aCommandEditSavesSyncsAndAnnounces(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = operator(context);
    TestPlayers.sent(editor);
    TestPlayers.sent(watcher);

    run(server, editor, "grahambartley_test_server general radius 32");

    context.assertEquals(WorldConfigs.value(ConfigFixtures.RADIUS), 32, "the radius in memory");
    context.assertEquals(saved(server, ConfigFixtures.RADIUS), 32, "the radius in the file");
    final List<Object> seen = TestPlayers.sent(watcher);
    context.assertEquals(
        syncedIds(seen), Set.of(ConfigFixtures.RADIUS.id()), "the settings synced to a player");
    context.assertTrue(
        chat(seen).stream()
            .anyMatch(
                text ->
                    text.getContent().equals(changeMessage(ConfigFixtures.RADIUS).getContent())),
        "another operator is told about the change");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = SCREEN_EDIT)
  public void aScreenEditSavesSyncsAndReplies(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = TestPlayers.join(context, STAND);
    TestPlayers.declareChannels(watcher, ConfigSyncPayload.ID.id());
    TestPlayers.sent(watcher);

    final ConfigReplyPayload reply = screenEdit(editor, ConfigFixtures.DELAY, 80);

    context.assertTrue(reply.accepted(), "the screen edit is accepted");
    context.assertEquals(reply.requestId(), REQUEST, "the reply answers the request");
    context.assertEquals(WorldConfigs.value(ConfigFixtures.DELAY), 80, "the delay in memory");
    context.assertEquals(saved(server, ConfigFixtures.DELAY), 80, "the delay in the file");
    context.assertEquals(
        syncedIds(TestPlayers.sent(watcher)),
        Set.of(ConfigFixtures.DELAY.id()),
        "the settings synced to a player");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = SAME_REFUSAL)
  public void aBadValueIsRefusedTheSameBothWays(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    TestPlayers.sent(editor);

    run(server, editor, "grahambartley_test_server general radius 900");
    final List<Text> errors = chat(TestPlayers.sent(editor));
    final ConfigReplyPayload reply = screenEdit(editor, ConfigFixtures.RADIUS, 900);

    context.assertEquals(errors.size(), 1, "the command sends one error");
    context.assertTrue(reply.refusal().isPresent(), "the screen edit is refused");
    context.assertEquals(
        errors.getFirst().getSiblings().getFirst(),
        reply.refusal().get(),
        "the command and the screen give the same reason");
    context.assertEquals(
        WorldConfigs.value(ConfigFixtures.RADIUS),
        ConfigFixtures.RADIUS.defaultValue(),
        "the radius is unchanged");
    TestPlayers.finish(context, editor);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = READ_ONLY)
  public void aPlayerWhoIsNotAnOperatorCannotEdit(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity player = TestPlayers.join(context, STAND);

    final ConfigReplyPayload reply = screenEdit(player, ConfigFixtures.CHANCE, 50.0);
    final String command = "grahambartley_test_server general chance 50";
    final boolean commandParses =
        !server
            .getCommandManager()
            .getDispatcher()
            .parse(command, player.getCommandSource())
            .getReader()
            .canRead();

    context.assertEquals(
        reply.refusal(),
        Optional.of(Text.translatable(Config.key("reason.read_only"))),
        "the screen edit is refused as read only");
    context.assertFalse(commandParses, "the set command is not available");
    context.assertEquals(
        WorldConfigs.value(ConfigFixtures.CHANCE),
        ConfigFixtures.CHANCE.defaultValue(),
        "the chance is unchanged");
    TestPlayers.finish(context, player);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = LANG)
  public void theFixtureLangHasEveryKey(final TestContext context) {
    final List<String> missing =
        ConfigLangCheck.missing(ConfigFixtures.SPEC, fixtureLang().keySet());
    context.assertTrue(missing.isEmpty(), "the fixture lang is missing " + missing);
    context.complete();
  }

  private static MinecraftServer reset(final TestContext context) {
    final MinecraftServer server = context.getWorld().getServer();
    final Map<Setting<?>, Object> defaults = new LinkedHashMap<>();
    ConfigFixtures.SPEC
        .worldSettings()
        .forEach(setting -> defaults.put(setting, setting.defaultValue()));
    WorldEditor.edit(server, ConfigFixtures.SPEC, defaults, Optional.empty());
    return server;
  }

  private static ServerPlayerEntity operator(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, STAND);
    TestPlayers.makeOperator(player);
    TestPlayers.declareChannels(player, ConfigSyncPayload.ID.id());
    return player;
  }

  private static void run(
      final MinecraftServer server, final ServerPlayerEntity player, final String command) {
    server.getCommandManager().executeWithPrefix(player.getCommandSource(), command);
  }

  private static ConfigReplyPayload screenEdit(
      final ServerPlayerEntity player, final Setting<?> setting, final Object value) {
    final Map<Setting<?>, Object> edit = new LinkedHashMap<>();
    edit.put(setting, value);
    final WireBatch batch =
        new WireBatch(ConfigFixtures.MOD_ID, REQUEST, false, WireValues.of(edit));
    return ConfigNetworking.receive(ConfigEditPayload.of(batch), player);
  }

  private static int saved(final MinecraftServer server, final Setting<?> setting) {
    final Path file =
        server.getSavePath(WorldSavePath.ROOT).resolve(ConfigFixtures.SPEC.worldFile());
    try {
      final JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
      return root.getAsJsonObject(setting.section().jsonKey()).get(setting.jsonKey()).getAsInt();
    } catch (IOException error) {
      throw new IllegalStateException("Could not read " + file, error);
    }
  }

  private static Set<String> syncedIds(final List<Object> packets) {
    return packets.stream()
        .filter(CustomPayloadS2CPacket.class::isInstance)
        .map(packet -> ((CustomPayloadS2CPacket) packet).payload())
        .filter(ConfigSyncPayload.class::isInstance)
        .map(payload -> ConfigWire.decode(((ConfigSyncPayload) payload).body()).orElseThrow())
        .filter(batch -> batch.modId().equals(ConfigFixtures.MOD_ID) && !batch.full())
        .flatMap(batch -> batch.values().keySet().stream())
        .collect(Collectors.toSet());
  }

  private static List<Text> chat(final List<Object> packets) {
    return packets.stream()
        .filter(GameMessageS2CPacket.class::isInstance)
        .map(packet -> ((GameMessageS2CPacket) packet).content())
        .toList();
  }

  private static Text changeMessage(final Setting<?> setting) {
    return WorldEditor.changeMessage(
        ConfigFixtures.SPEC, setting, WorldConfigs.values(ConfigFixtures.SPEC));
  }

  private static Map<String, String> fixtureLang() {
    final String path = "/assets/" + ConfigFixtures.MOD_ID + "/lang/en_us.json";
    try (InputStream stream = ConfigGameTest.class.getResourceAsStream(path)) {
      final JsonObject lang =
          JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
              .getAsJsonObject();
      final Map<String, String> keys = new LinkedHashMap<>();
      lang.entrySet().forEach(entry -> keys.put(entry.getKey(), entry.getValue().getAsString()));
      return keys;
    } catch (IOException error) {
      throw new IllegalStateException("Could not read " + path, error);
    }
  }
}
