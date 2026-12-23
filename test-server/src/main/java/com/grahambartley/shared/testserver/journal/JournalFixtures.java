package com.grahambartley.shared.testserver.journal;

import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.api.JournalEvents;
import com.grahambartley.shared.journal.api.JournalMigration;
import com.grahambartley.shared.journal.api.Journals;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class JournalFixtures implements ModInitializer {

  public static final String MOD_ID = "gb_test_server";
  public static final String NEW_READER = "new-reader";
  public static final String LEGACY_GIVEN = MOD_ID + ":journals_given";
  public static final String LEGACY_FIELD_NOTES = "notes";

  public static final Journal FIELD_NOTES = Journals.register(id("field_notes"));
  public static final Journal BLUEPRINTS = Journals.register(id("blueprints"));

  private static final Map<UUID, Map<Identifier, Integer>> SHARES = new ConcurrentHashMap<>();

  @Override
  public void onInitialize() {
    JournalMigration.adoptGiven(
        Identifier.of(LEGACY_GIVEN), Map.of(LEGACY_FIELD_NOTES, FIELD_NOTES));
    Journals.giveOnJoin(
        player ->
            NEW_READER.equals(player.getGameProfile().getName())
                ? Optional.of(FIELD_NOTES)
                : Optional.empty());
    JournalEvents.PROGRESS.register(
        (player, journal, openShare) ->
            SHARES
                .computeIfAbsent(player.getUuid(), reader -> new ConcurrentHashMap<>())
                .put(journal.id(), openShare));
  }

  static Optional<Integer> toldShare(final ServerPlayerEntity player, final Journal journal) {
    return Optional.ofNullable(SHARES.getOrDefault(player.getUuid(), Map.of()).get(journal.id()));
  }

  static List<Journal> all() {
    return List.of(FIELD_NOTES, BLUEPRINTS);
  }

  public static Identifier id(final String path) {
    return Identifier.of(MOD_ID, path);
  }
}
