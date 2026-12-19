package com.grahambartley.shared.testserver.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.network.ConfigEditPayload;
import com.grahambartley.shared.config.network.ConfigNetworking;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.network.WireValues;
import com.grahambartley.shared.config.spec.ConfigLangCheck;
import com.grahambartley.shared.config.spec.IdentifierListKind;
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
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

public final class ConfigGameTest implements FabricGameTest {

  private static final String SCREEN_EDIT = "ConfigGameTest.aScreenEditSavesSyncsAndReplies";
  private static final String LOAD_ORDER =
      "ConfigGameTest.worldSettingsAreOpenWhenBiomesAreModified";
  private static final String COMMAND_EDIT = "ConfigGameTest.aCommandEditSavesSyncsAndAnnounces";
  private static final String SAME_REFUSAL = "ConfigGameTest.aBadValueIsRefusedTheSameBothWays";
  private static final String READ_ONLY = "ConfigGameTest.aPlayerWhoIsNotAnOperatorCannotEdit";
  private static final String CHOICES = "ConfigGameTest.idChoicesLeaveOutAir";
  private static final String LANG = "ConfigGameTest.theFixtureLangHasEveryKey";
  private static final String UNUSABLE = "ConfigGameTest.anEditTheServerCannotUseIsRefused";
  private static final BlockPos STAND = new BlockPos(0, 1, 0);
  private static final int REQUEST = 7;
  private static final String ANNOUNCEMENT =
      "Changed Shared Test Server settings: Radius to 32 blocks";

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = LOAD_ORDER)
  public void worldSettingsAreOpenWhenBiomesAreModified(final TestContext context) {
    context.assertEquals(
        ConfigFixtures.openDuringBiomes(),
        Optional.of(true),
        "world settings are loaded before biome modifications run");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = COMMAND_EDIT)
  public void aCommandEditSavesSyncsAndAnnounces(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = operator(context);
    final ServerPlayerEntity bystander = TestPlayers.join(context, STAND);
    TestPlayers.sent(editor);
    TestPlayers.sent(watcher);
    TestPlayers.sent(bystander);

    run(server, editor, "grahambartley_test_server general radius 32");

    context.assertEquals(WorldConfigs.value(ConfigFixtures.RADIUS), 32, "the radius in memory");
    context.assertEquals(saved(server, ConfigFixtures.RADIUS), 32, "the radius in the file");
    final List<Object> seen = TestPlayers.sent(watcher);
    context.assertEquals(
        syncedIds(seen), Set.of(ConfigFixtures.RADIUS.id()), "the settings synced to a player");
    context.assertEquals(
        chat(seen).stream().map(Text::getString).toList(),
        List.of(ANNOUNCEMENT),
        "another operator is told about the change");
    context.assertEquals(
        chat(TestPlayers.sent(editor)).stream().map(Text::getString).toList(),
        List.of("Set Radius to 32 blocks"),
        "the editor gets the command reply and no announcement");
    context.assertEquals(
        chat(TestPlayers.sent(bystander)),
        List.of(),
        "a player who is not an operator is not told");
    TestPlayers.finish(context, editor, watcher, bystander);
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
        errors.getFirst().getString(),
        "Radius: Must be 1 to 64 blocks",
        "the command gives the reason");
    context.assertEquals(
        reply.refusal().get().getString(),
        "Radius: Must be 1 to 64 blocks",
        "the screen gives the same reason");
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
        reply.refusal().map(Text::getString),
        Optional.of("Only operators can change world settings"),
        "the screen edit is refused as read only");
    context.assertFalse(commandParses, "the set command is not available");
    context.assertEquals(
        WorldConfigs.value(ConfigFixtures.CHANCE),
        ConfigFixtures.CHANCE.defaultValue(),
        "the chance is unchanged");
    TestPlayers.finish(context, player);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = UNUSABLE)
  public void anEditTheServerCannotUseIsRefused(final TestContext context) {
    reset(context);
    final ServerPlayerEntity editor = operator(context);

    context.assertEquals(
        refusal(ConfigNetworking.receive(new ConfigEditPayload(new byte[] {9, 9, 9}), editor)),
        "The server could not read that change",
        "a body that does not decode");
    context.assertEquals(
        refusal(wireEdit(editor, "no_such_mod", Map.of("general.radius", new WireValue.Whole(5)))),
        "The server does not have that mod",
        "an unknown mod");
    context.assertEquals(
        refusal(
            wireEdit(
                editor, ConfigFixtures.MOD_ID, Map.of("general.nothing", new WireValue.Whole(5)))),
        "The server has no setting called general.nothing",
        "an unknown setting");
    context.assertEquals(
        refusal(
            wireEdit(
                editor,
                ConfigFixtures.MOD_ID,
                Map.of(ConfigFixtures.CHANCE.id(), new WireValue.Fraction(Double.NaN)))),
        "Chance: Must be a number",
        "a number that is not finite");
    context.assertEquals(
        WorldConfigs.value(ConfigFixtures.CHANCE),
        ConfigFixtures.CHANCE.defaultValue(),
        "the chance is unchanged");
    TestPlayers.finish(context, editor);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = LANG)
  public void theFixtureLangHasEveryKey(final TestContext context) {
    final List<String> missing =
        ConfigLangCheck.missing(ConfigFixtures.SPEC, fixtureLang().keySet());
    context.assertTrue(missing.isEmpty(), "the fixture lang is missing " + missing);
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = CHOICES)
  public void idChoicesLeaveOutAir(final TestContext context) {
    final Set<Identifier> items =
        IdentifierListKind.choices(Registries.ITEM).collect(Collectors.toSet());
    final Set<Identifier> blocks =
        IdentifierListKind.choices(Registries.BLOCK).collect(Collectors.toSet());
    final Set<Identifier> entities =
        IdentifierListKind.choices(Registries.ENTITY_TYPE).collect(Collectors.toSet());

    context.assertFalse(items.contains(Identifier.ofVanilla("air")), "air is not an item choice");
    context.assertTrue(items.contains(Identifier.ofVanilla("torch")), "a torch is an item choice");
    for (final String air : List.of("air", "cave_air", "void_air")) {
      context.assertFalse(
          blocks.contains(Identifier.ofVanilla(air)), air + " is not a block choice");
    }
    context.assertTrue(blocks.contains(Identifier.ofVanilla("stone")), "stone is a block choice");
    context.assertTrue(
        entities.contains(Identifier.ofVanilla("pig")),
        "the entity registry keeps its default entry");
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

  private static ConfigReplyPayload wireEdit(
      final ServerPlayerEntity player, final String modId, final Map<String, WireValue> values) {
    return ConfigNetworking.receive(
        ConfigEditPayload.of(new WireBatch(modId, REQUEST, false, values)), player);
  }

  private static String refusal(final ConfigReplyPayload reply) {
    return reply.refusal().map(Text::getString).orElse("accepted");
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
