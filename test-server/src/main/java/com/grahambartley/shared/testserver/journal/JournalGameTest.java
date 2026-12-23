package com.grahambartley.shared.testserver.journal;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.journal.api.Journal;
import com.grahambartley.shared.journal.api.Journals;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class JournalGameTest implements FabricGameTest {

  private static final String ARENA = "gb_test_server:gun_arena";
  private static final BlockPos STAND = new BlockPos(4, 2, 4);
  private static final Identifier VAULT_ENTRY = JournalFixtures.id("places/vault");
  private static final Identifier CAMP_ENTRY = JournalFixtures.id("places/camp");
  private static final Identifier VAULT_FOUND = JournalFixtures.id("journal/found_the_vault");
  private static final Identifier OPEN_BOOK = Identifier.of("patchouli", "open_book");
  private static final String ATTACHMENTS = "fabric:attachments";

  private static int carried(final ServerPlayerEntity player, final Journal journal) {
    return player.getInventory().count(journal.item());
  }

  private static void earn(final ServerPlayerEntity player, final Identifier id) {
    final AdvancementEntry advancement = player.getServer().getAdvancementLoader().get(id);
    advancement
        .value()
        .criteria()
        .keySet()
        .forEach(
            criterion -> player.getAdvancementTracker().grantCriterion(advancement, criterion));
  }

  private static long booksOpened(final ServerPlayerEntity player) {
    return ReceivedPackets.ofType(player, CustomPayloadS2CPacket.class).stream()
        .filter(packet -> packet.payload().getId().id().equals(OPEN_BOOK))
        .count();
  }

  private static NbtCompound legacySave() {
    try {
      return StringNbtReader.parse(
          "{\""
              + ATTACHMENTS
              + "\":{\""
              + JournalFixtures.LEGACY_GIVEN
              + "\":[\""
              + JournalFixtures.LEGACY_FIELD_NOTES
              + "\"]}}");
    } catch (final CommandSyntaxException malformed) {
      throw new IllegalStateException(malformed);
    }
  }

  @GameTest(templateName = ARENA, batchId = "JournalGameTest.aNewPlayerIsGivenTheirJournalOnce")
  public void aNewPlayerIsGivenTheirJournalOnce(final TestContext context) {
    final TestPlayerSpec reader =
        TestPlayerSpec.at(STAND).named(JournalFixtures.NEW_READER).withId(UUID.randomUUID());
    final ServerPlayerEntity first = TestPlayers.join(context, reader);
    context.assertEquals(carried(first, JournalFixtures.FIELD_NOTES), 1, "given on joining");
    context.assertTrue(first.getMainHandStack().isEmpty(), "the hand stays free");
    first.getInventory().clear();
    TestPlayers.leave(first);

    final ServerPlayerEntity again = TestPlayers.join(context, reader);
    context.assertEquals(
        carried(again, JournalFixtures.FIELD_NOTES), 0, "not given again after losing it");
    context.assertFalse(
        Journals.giveOnce(again, JournalFixtures.FIELD_NOTES), "still counts as given");
    Journals.give(again, JournalFixtures.FIELD_NOTES);
    context.assertTrue(
        Journals.carries(again, JournalFixtures.FIELD_NOTES), "a lost one is replaced on request");
    TestPlayers.finish(context, again);
  }

  @GameTest(
      templateName = ARENA,
      batchId = "JournalGameTest.anEntryOpensWhenItsAdvancementIsEarned")
  public void anEntryOpensWhenItsAdvancementIsEarned(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, STAND);
    final Journal notes = JournalFixtures.FIELD_NOTES;
    context.assertTrue(Journals.isOpen(player, notes, CAMP_ENTRY), "an entry always open");
    context.assertFalse(Journals.isOpen(player, notes, VAULT_ENTRY), "hidden at first");
    final int before = Journals.openShare(player, notes);
    context.runAtTick(
        5,
        () -> {
          context.assertEquals(
              JournalFixtures.toldShare(player, notes), Optional.of(before), "told on joining");
          earn(player, VAULT_FOUND);
          context.assertTrue(Journals.isOpen(player, notes, VAULT_ENTRY), "open once earned");
          context.assertEquals(Journals.openShare(player, notes), 100, "all of it is open");
        });
    context.runAtTick(
        10,
        () -> {
          context.assertTrue(before < 100, "not all of it was open");
          context.assertEquals(
              JournalFixtures.toldShare(player, notes), Optional.of(100), "told once earned");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = ARENA, batchId = "JournalGameTest.usingAJournalOpensIt")
  public void usingAJournalOpensIt(final TestContext context) {
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(STAND).declaring(OPEN_BOOK));
    final var journal = JournalFixtures.FIELD_NOTES.item().getDefaultStack();
    player.setStackInHand(Hand.MAIN_HAND, journal);
    context.assertEquals(booksOpened(player), 0L, "closed at first");
    journal.use(player.getWorld(), player, Hand.MAIN_HAND);
    context.assertEquals(booksOpened(player), 1L, "opened by using it");
    Journals.open(player, JournalFixtures.BLUEPRINTS);
    context.assertEquals(booksOpened(player), 2L, "opened by the mod");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = ARENA,
      batchId = "JournalGameTest.aJournalGivenBeforeTheModuleIsNotGivenAgain")
  public void aJournalGivenBeforeTheModuleIsNotGivenAgain(final TestContext context) {
    final ServerPlayerEntity player = TestPlayers.join(context, STAND);
    final NbtCompound saved = player.writeNbt(new NbtCompound());
    player.readNbt(saved.copyFrom(legacySave()));
    context.assertFalse(
        Journals.giveOnce(player, JournalFixtures.FIELD_NOTES), "the old save counts");
    context.assertTrue(
        Journals.giveOnce(player, JournalFixtures.BLUEPRINTS), "a book it never had is given");
    final NbtCompound moved = player.writeNbt(new NbtCompound()).getCompound(ATTACHMENTS);
    context.assertFalse(moved.contains(JournalFixtures.LEGACY_GIVEN), "the old save is gone");
    context.assertTrue(moved.contains("gb_journal:given"), "the module saves it now");
    TestPlayers.finish(context, player);
  }

  @GameTest(templateName = ARENA, batchId = "JournalGameTest.theSampleBooksHaveNoProblems")
  public void theSampleBooksHaveNoProblems(final TestContext context) {
    for (final Journal journal : JournalFixtures.all()) {
      context.assertEquals(
          Journals.problems(context.getWorld().getServer(), journal),
          List.of(),
          journal.id().toString());
    }
    context.complete();
  }
}
