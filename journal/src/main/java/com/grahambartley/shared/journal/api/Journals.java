package com.grahambartley.shared.journal.api;

import com.grahambartley.shared.journal.book.BookFiles;
import com.grahambartley.shared.journal.book.BookProgress;
import com.grahambartley.shared.journal.book.RegisteredJournals;
import com.grahambartley.shared.journal.given.GivenAttachment;
import com.grahambartley.shared.journal.given.Handing;
import com.grahambartley.shared.journal.given.JoinGifts;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import vazkii.patchouli.api.PatchouliAPI;

public final class Journals {

  private Journals() {}

  public static Journal register(final Identifier id) {
    return RegisteredJournals.register(id);
  }

  public static void give(final ServerPlayerEntity player, final Journal journal) {
    Handing.hand(player, journal);
    GivenAttachment.set(player, GivenAttachment.get(player).with(journal.id()));
  }

  public static boolean giveOnce(final ServerPlayerEntity player, final Journal journal) {
    if (GivenAttachment.get(player).has(journal.id())) {
      return false;
    }
    give(player, journal);
    return true;
  }

  public static void giveOnJoin(final Function<ServerPlayerEntity, Optional<Journal>> owed) {
    JoinGifts.add(owed);
  }

  public static boolean carries(final PlayerEntity player, final Journal journal) {
    return player.getInventory().containsAny(stack -> stack.isOf(journal.item()));
  }

  public static void open(final ServerPlayerEntity player, final Journal journal) {
    PatchouliAPI.get().openBookGUI(player, journal.id());
  }

  public static boolean isOpen(
      final ServerPlayerEntity player, final Journal journal, final Identifier entry) {
    return BookProgress.isOpen(player, journal, entry);
  }

  public static int openShare(final ServerPlayerEntity player, final Journal journal) {
    return BookProgress.openShare(player, journal);
  }

  public static List<String> problems(final MinecraftServer server, final Journal journal) {
    return BookFiles.problems(server, journal);
  }
}
