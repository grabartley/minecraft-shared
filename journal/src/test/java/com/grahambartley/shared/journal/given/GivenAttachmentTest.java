package com.grahambartley.shared.journal.given;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.journal.TestJournals;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GivenAttachmentTest {

  private static final AttachmentType<List<String>> OLD =
      AttachmentRegistry.create(
          Identifier.of("journal_test", "old_given"),
          builder -> builder.persistent(Codec.STRING.listOf()));

  private final FakeAttachmentTarget player = new FakeAttachmentTarget();

  private static List<GivenAdoptions.Adoption> adoptions() {
    return List.of(
        new GivenAdoptions.Adoption(
            OLD, Map.of("notes", TestJournals.NOTEBOOK, "ledger", TestJournals.LEDGER)));
  }

  @Test
  @DisplayName("a player starts with no books given and nothing saved")
  void none() {
    assertEquals(GivenJournals.NONE, GivenAttachment.get(player));
    GivenAttachment.set(player, GivenJournals.NONE);
    assertFalse(player.hasAttached(GivenAttachment.TYPE));
  }

  @Test
  @DisplayName("a given book is remembered on the player")
  void remembers() {
    final GivenJournals given = GivenJournals.NONE.with(TestJournals.NOTEBOOK.id());
    GivenAttachment.set(player, given);
    assertEquals(given, GivenAttachment.get(player));
  }

  @Test
  @DisplayName("books a mod recorded before are added to what the module holds, then its own go")
  void adopts() {
    player.setAttached(OLD, List.of("notes"));
    GivenAttachment.set(player, GivenJournals.NONE.with(TestJournals.LEDGER.id()));
    GivenAttachment.adopt(player, adoptions());
    assertEquals(
        new GivenJournals(Set.of(TestJournals.NOTEBOOK.id(), TestJournals.LEDGER.id())),
        GivenAttachment.get(player));
    assertFalse(player.hasAttached(OLD));
  }

  @Test
  @DisplayName("a player the mod never saved anything for is left alone")
  void nothingToAdopt() {
    GivenAttachment.adopt(player, adoptions());
    assertFalse(player.hasAttached(GivenAttachment.TYPE));
  }
}
