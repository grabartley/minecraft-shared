package com.grahambartley.shared.testserver.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.shared.config.access.ConfigAccess;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingsSync;
import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.shared.config.network.ConfigEditPayload;
import com.grahambartley.shared.config.network.ConfigNetworking;
import com.grahambartley.shared.config.network.ConfigReplyPayload;
import com.grahambartley.shared.config.network.ConfigSyncPayload;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.network.WireValues;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

public final class ConfigGameTest implements FabricGameTest {

  private static final String ID_MAP = "ConfigGameTest.anIdMapChangedByCommandSavesAndSyncs";
  private static final String SCREEN_EDIT = "ConfigGameTest.aScreenEditSavesSyncsAndReplies";
  private static final String LOAD_ORDER =
      "ConfigGameTest.worldSettingsAreOpenWhenBiomesAreModified";
  private static final String COMMAND_EDIT = "ConfigGameTest.aCommandEditSavesSyncsAndAnnounces";
  private static final String SAME_REFUSAL = "ConfigGameTest.aBadValueIsRefusedTheSameBothWays";
  private static final String READ_ONLY = "ConfigGameTest.aPlayerWhoIsNotAnOperatorCannotEdit";
  private static final String UNUSABLE = "ConfigGameTest.anEditTheServerCannotUseIsRefused";
  private static final String OWN_ROOT = "ConfigGameTest.aModsOwnRootKeepsItsRequirement";
  private static final String DOTTED_KEY = "ConfigGameTest.aDottedKeyIsSetShownAndResetByCommand";
  private static final String RECEIVED = "ConfigGameTest.aModReadsTheSettingsItsPlayersHold";
  private static final String KEYS = "ConfigGameTest.aSettingNamedByItsKeyAloneSavesAndSyncs";
  private static final String ALLOW_LIST =
      "ConfigGameTest.anAllowListChangedByCommandSavesAndSyncs";
  private static final BlockPos STAND = new BlockPos(0, 1, 0);
  private static final int REQUEST = 7;
  private static final String ANNOUNCEMENT = "Changed GB Test Server settings: Radius to 32 blocks";

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = LOAD_ORDER)
  public void worldSettingsAreOpenWhenBiomesAreModified(final TestContext context) {
    context.assertEquals(
        BiomeSettingsCheck.openDuringBiomes(),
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
    ReceivedPackets.take(editor);
    ReceivedPackets.take(watcher);
    ReceivedPackets.take(bystander);

    ClientActions.command(editor, "gb_test_server general radius 32");

    context.assertEquals(WorldSettings.value(ConfigFixtures.RADIUS), 32, "the radius in memory");
    context.assertEquals(saved(server, ConfigFixtures.RADIUS), 32, "the radius in the file");
    final List<Object> seen = ReceivedPackets.take(watcher);
    context.assertEquals(
        syncedIds(seen), Set.of(ConfigFixtures.RADIUS.id()), "the settings synced to a player");
    context.assertEquals(
        chat(seen).stream().map(Text::getString).toList(),
        List.of(ANNOUNCEMENT),
        "another operator is told about the change");
    context.assertEquals(
        chat(ReceivedPackets.take(editor)).stream().map(Text::getString).toList(),
        List.of("Set Radius to 32 blocks"),
        "the editor gets the command reply and no announcement");
    context.assertEquals(
        chat(ReceivedPackets.take(bystander)),
        List.of(),
        "a player who is not an operator is not told");

    WorldSettings.set(editor.getCommandSource(), ConfigFixtures.RADIUS, 16);

    context.assertEquals(WorldSettings.value(ConfigFixtures.RADIUS), 16, "the radius a mod set");
    context.assertEquals(
        chat(ReceivedPackets.take(watcher)).size(), 1, "another operator is told what a mod set");
    context.assertEquals(
        chat(ReceivedPackets.take(editor)),
        List.of(),
        "the player who ran the mod's command gets no announcement");
    TestPlayers.finish(context, editor, watcher, bystander);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = ID_MAP)
  public void anIdMapChangedByCommandSavesAndSyncs(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = operator(context);
    final AtomicReference<Map<Identifier, Boolean>> heard = new AtomicReference<>();
    WorldSettings.onChange(
        ConfigFixtures.BLOCKS,
        (from, value) -> {
          if (from == server) {
            heard.set(value);
          }
        });
    ReceivedPackets.take(watcher);

    ClientActions.command(editor, "gb_test_server general blocks chest=true,other_mod:crate=false");

    final Map<Identifier, Boolean> expected =
        Map.of(Identifier.ofVanilla("chest"), true, Identifier.of("other_mod", "crate"), false);
    context.assertEquals(
        WorldSettings.value(ConfigFixtures.BLOCKS), expected, "the id map in memory");
    context.assertEquals(
        savedJson(server, ConfigFixtures.BLOCKS),
        JsonParser.parseString("{\"minecraft:chest\": true, \"other_mod:crate\": false}"),
        "the id map in the file");
    context.assertEquals(
        synced(ReceivedPackets.take(watcher)),
        Map.of(ConfigFixtures.BLOCKS.id(), new WireValue.Flags(expected)),
        "the id map synced to a player");
    context.assertEquals(heard.get(), expected, "the id map the server's listener heard");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = ALLOW_LIST)
  public void anAllowListChangedByCommandSavesAndSyncs(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = watcher(context);
    ReceivedPackets.take(editor);
    ReceivedPackets.take(watcher);
    final List<Identifier> expected = List.of(Identifier.ofVanilla("mending"));

    ClientActions.command(editor, "gb_test_server general enchantments mending");

    context.assertEquals(
        WorldSettings.value(ConfigFixtures.ENCHANTMENTS), expected, "the allow list in memory");
    context.assertEquals(
        savedJson(server, ConfigFixtures.ENCHANTMENTS),
        JsonParser.parseString("[\"minecraft:mending\"]"),
        "the allow list in the file");
    context.assertEquals(
        synced(ReceivedPackets.take(watcher)),
        Map.of(ConfigFixtures.ENCHANTMENTS.id(), new WireValue.Ids(expected)),
        "the allow list synced to a player");

    ReceivedPackets.take(editor);
    ClientActions.command(editor, "gb_test_server general enchantments none");
    context.assertEquals(
        WorldSettings.value(ConfigFixtures.ENCHANTMENTS), expected, "allowing none is refused");
    context.assertEquals(
        chat(ReceivedPackets.take(editor)).stream().map(Text::getString).toList(),
        List.of("Could not read none as a list of ids. Use all to allow everything"),
        "the refusal the editor reads");

    ClientActions.command(editor, "gb_test_server general enchantments all");
    context.assertEquals(
        WorldSettings.value(ConfigFixtures.ENCHANTMENTS), List.of(), "every enchantment allowed");
    context.assertEquals(
        chat(ReceivedPackets.take(editor)).stream().map(Text::getString).toList(),
        List.of("Set Enchantments to All"),
        "the reply the editor reads");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = DOTTED_KEY)
  public void aDottedKeyIsSetShownAndResetByCommand(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = watcher(context);
    ReceivedPackets.take(watcher);

    ClientActions.command(editor, "gb_test_server general respawnDays night 9");

    context.assertEquals(WorldSettings.value(ConfigFixtures.NIGHT_DELAY), 9, "the days in memory");
    context.assertEquals(
        savedSection(server, ConfigFixtures.NIGHT_DELAY).get("respawnDays"),
        JsonParser.parseString("{\"night\": 9}"),
        "the days in the file");
    context.assertEquals(
        synced(ReceivedPackets.take(watcher)),
        Map.of("general.respawnDays.night", new WireValue.Whole(9)),
        "the days synced to a player");

    ReceivedPackets.take(editor);
    ClientActions.command(editor, "gb_test_server general respawnDays night");
    context.assertEquals(
        chat(ReceivedPackets.take(editor)).stream().map(Text::getString).toList(),
        List.of("Night respawn (general respawnDays night): 9 days", "1 or more days, default 3"),
        "the command shows the value");

    ClientActions.command(editor, "gb_test_server reset general respawnDays night");
    context.assertEquals(WorldSettings.value(ConfigFixtures.NIGHT_DELAY), 3, "the days reset");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = KEYS)
  public void aSettingNamedByItsKeyAloneSavesAndSyncs(final TestContext context) {
    final MinecraftServer server = context.getWorld().getServer();
    setToDefault(server, ConfigFixtures.PACE);
    setToDefault(server, ConfigFixtures.STATION);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = watcher(context);
    ReceivedPackets.take(editor);
    ReceivedPackets.take(watcher);

    ClientActions.command(editor, "gb_test_keys config pace 10");
    ClientActions.command(editor, "gb_test_keys config station Night Owl FM");

    context.assertEquals(WorldSettings.value(ConfigFixtures.PACE), 10, "the pace in memory");
    context.assertEquals(
        WorldSettings.value(ConfigFixtures.STATION), "Night Owl FM", "the station in memory");
    context.assertEquals(
        savedSection(server, ConfigFixtures.KEYS_SPEC, ConfigFixtures.STATION),
        JsonParser.parseString("{\"pace\": 10, \"station\": \"Night Owl FM\"}"),
        "both in the file");
    context.assertEquals(
        synced(ReceivedPackets.take(watcher), ConfigFixtures.KEYS_SPEC),
        Map.of(
            ConfigFixtures.PACE.id(),
            new WireValue.Whole(10),
            ConfigFixtures.STATION.id(),
            new WireValue.Word("Night Owl FM")),
        "both synced to a player");
    context.assertEquals(
        chat(ReceivedPackets.take(editor)).stream().map(Text::getString).toList(),
        List.of("Set Pace to 10 ticks", "Set Station to Night Owl FM"),
        "the replies the editor reads");

    WorldSettings.showStatus(watcher.getCommandSource(), ConfigFixtures.KEYS_SPEC);
    context.assertEquals(
        chat(ReceivedPackets.take(watcher)).stream().map(Text::getString).toList(),
        List.of(
            "GB Test Keys settings", "Pace (pace): 10 ticks", "Station (station): Night Owl FM"),
        "the list a mod shows on a command of its own");

    ClientActions.command(editor, "gb_test_keys config reset");
    context.assertEquals(WorldSettings.value(ConfigFixtures.PACE), 20, "the pace reset");
    context.assertEquals(WorldSettings.value(ConfigFixtures.STATION), "", "the station reset");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = RECEIVED)
  public void aModReadsTheSettingsItsPlayersHold(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity connected = watcher(context);
    ReceivedPackets.take(connected);

    WorldSettings.set(server, ConfigFixtures.DELAY, 80);

    final ServerPlayerEntity joining = watcher(context);
    context.assertEquals(held(connected), Optional.of(80), "the connected player's value");
    context.assertEquals(held(joining), Optional.of(80), "the joining player's value");
    WorldSettings.set(server, ConfigFixtures.DELAY, ConfigFixtures.DELAY.defaultValue());
    TestPlayers.finish(context, connected, joining);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = OWN_ROOT)
  public void aModsOwnRootKeepsItsRequirement(final TestContext context) {
    final MinecraftServer server = context.getWorld().getServer();
    final CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
    CommandRegistrationCallback.EVENT.register(
        (target, registries, environment) -> {
          if (target == dispatcher) {
            target.register(
                CommandManager.literal(ConfigFixtures.MOD_ID)
                    .requires(source -> source.hasPermissionLevel(TestPlayers.OPERATOR_LEVEL)));
          }
        });

    CommandRegistrationCallback.EVENT
        .invoker()
        .register(
            dispatcher,
            CommandManager.createRegistryAccess(server.getRegistryManager()),
            CommandManager.RegistrationEnvironment.DEDICATED);

    final CommandNode<ServerCommandSource> root =
        dispatcher.getRoot().getChild(ConfigFixtures.MOD_ID);
    context.assertTrue(root.getChild("status") != null, "the settings commands are on the root");
    context.assertTrue(
        root.canUse(server.getCommandSource().withLevel(TestPlayers.OPERATOR_LEVEL)),
        "an operator can use the root");
    context.assertFalse(
        root.canUse(server.getCommandSource().withLevel(ConfigAccess.OPERATOR_LEVEL)),
        "the level that settings need is not enough for the root");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = SCREEN_EDIT)
  public void aScreenEditSavesSyncsAndReplies(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    final ServerPlayerEntity watcher = watcher(context);
    ReceivedPackets.take(watcher);

    final ConfigReplyPayload reply = screenEdit(editor, ConfigFixtures.DELAY, 80);

    context.assertTrue(reply.accepted(), "the screen edit is accepted");
    context.assertEquals(reply.requestId(), REQUEST, "the reply answers the request");
    context.assertEquals(WorldSettings.value(ConfigFixtures.DELAY), 80, "the delay in memory");
    context.assertEquals(saved(server, ConfigFixtures.DELAY), 80, "the delay in the file");
    context.assertEquals(
        syncedIds(ReceivedPackets.take(watcher)),
        Set.of(ConfigFixtures.DELAY.id()),
        "the settings synced to a player");
    TestPlayers.finish(context, editor, watcher);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = SAME_REFUSAL)
  public void aBadValueIsRefusedTheSameBothWays(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity editor = operator(context);
    ReceivedPackets.take(editor);

    ClientActions.command(editor, "gb_test_server general radius 900");
    final List<Text> errors = chat(ReceivedPackets.take(editor));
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
        WorldSettings.value(ConfigFixtures.RADIUS),
        ConfigFixtures.RADIUS.defaultValue(),
        "the radius is unchanged");
    TestPlayers.finish(context, editor);
  }

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = READ_ONLY)
  public void aPlayerWhoIsNotAnOperatorCannotEdit(final TestContext context) {
    final MinecraftServer server = reset(context);
    final ServerPlayerEntity player = TestPlayers.join(context, STAND);

    final ConfigReplyPayload reply = screenEdit(player, ConfigFixtures.CHANCE, 50.0);
    final String command = "gb_test_server general chance 50";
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
        WorldSettings.value(ConfigFixtures.CHANCE),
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
        WorldSettings.value(ConfigFixtures.CHANCE),
        ConfigFixtures.CHANCE.defaultValue(),
        "the chance is unchanged");
    TestPlayers.finish(context, editor);
  }

  private static MinecraftServer reset(final TestContext context) {
    final MinecraftServer server = context.getWorld().getServer();
    setToDefault(server, ConfigFixtures.DELAY);
    setToDefault(server, ConfigFixtures.RADIUS);
    setToDefault(server, ConfigFixtures.CHANCE);
    setToDefault(server, ConfigFixtures.BLOCKS);
    setToDefault(server, ConfigFixtures.ENCHANTMENTS);
    setToDefault(server, ConfigFixtures.NIGHT_DELAY);
    return server;
  }

  private static <T> void setToDefault(final MinecraftServer server, final Setting<T> setting) {
    WorldSettings.set(server, setting, setting.defaultValue());
  }

  private static ServerPlayerEntity operator(final TestContext context) {
    return TestPlayers.join(
        context, TestPlayerSpec.at(STAND).operator().declaring(SettingsSync.CHANNEL.id()));
  }

  private static ConfigReplyPayload screenEdit(
      final ServerPlayerEntity player, final Setting<?> setting, final Object value) {
    final WireBatch batch =
        new WireBatch(
            ConfigFixtures.MOD_ID,
            REQUEST,
            false,
            WireValues.of(Map.of(Declared.setting(setting), value)));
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

  private static int saved(final MinecraftServer server, final Setting<?> declared) {
    return savedJson(server, declared).getAsInt();
  }

  private static JsonElement savedJson(final MinecraftServer server, final Setting<?> declared) {
    return savedSection(server, declared).get(Declared.setting(declared).jsonKey());
  }

  private static JsonObject savedSection(final MinecraftServer server, final Setting<?> declared) {
    return savedSection(server, ConfigFixtures.SPEC, declared);
  }

  private static JsonObject savedSection(
      final MinecraftServer server, final ConfigSpec spec, final Setting<?> declared) {
    final DeclaredSetting<?> setting = Declared.setting(declared);
    final Path file = server.getSavePath(WorldSavePath.ROOT).resolve(spec.worldFile());
    try {
      final JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
      return root.getAsJsonObject(setting.section().jsonKey());
    } catch (IOException error) {
      throw new IllegalStateException("Could not read " + file, error);
    }
  }

  private static ServerPlayerEntity watcher(final TestContext context) {
    return TestPlayers.join(context, TestPlayerSpec.at(STAND).declaring(SettingsSync.CHANNEL.id()));
  }

  private static Optional<Integer> held(final ServerPlayerEntity player) {
    return SettingsSync.received(
            ConfigFixtures.SPEC, ReceivedPackets.payloads(player, CustomPayload.class))
        .map(values -> values.get(ConfigFixtures.DELAY));
  }

  private static Set<String> syncedIds(final List<Object> packets) {
    return synced(packets).keySet();
  }

  private static Map<String, WireValue> synced(final List<Object> packets) {
    return synced(packets, ConfigFixtures.SPEC);
  }

  private static Map<String, WireValue> synced(final List<Object> packets, final ConfigSpec spec) {
    return packets.stream()
        .filter(CustomPayloadS2CPacket.class::isInstance)
        .map(packet -> ((CustomPayloadS2CPacket) packet).payload())
        .filter(ConfigSyncPayload.class::isInstance)
        .map(payload -> ConfigWire.decode(((ConfigSyncPayload) payload).body()).orElseThrow())
        .filter(batch -> batch.modId().equals(Declared.spec(spec).modId()) && !batch.full())
        .flatMap(batch -> batch.values().entrySet().stream())
        .collect(
            Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (earlier, later) -> later));
  }

  private static List<Text> chat(final List<Object> packets) {
    return packets.stream()
        .filter(GameMessageS2CPacket.class::isInstance)
        .map(packet -> ((GameMessageS2CPacket) packet).content())
        .toList();
  }
}
