package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.learn.LearnSkillPayload;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

final class SkillsKit {

  static final String ARENA = "gb_test_server:gun_arena";
  static final BlockPos STAND = new BlockPos(4, 2, 4);
  static final int LOAD = 1;

  private static final String ATTACHMENTS = "fabric:attachments";

  private SkillsKit() {}

  static ServerPlayerEntity join(final TestContext context) {
    return TestPlayers.join(context, TestPlayerSpec.at(STAND).withoutJoinProtection());
  }

  static void ask(final ServerPlayerEntity player, final Identifier skill, final int rank) {
    player.networkHandler.onCustomPayload(
        new CustomPayloadC2SPacket(new LearnSkillPayload(skill, rank)));
  }

  static ServerPlayerEntity joinWithSave(
      final TestContext context, final Identifier attachment, final NbtElement saved) {
    final UUID id = UUID.randomUUID();
    final NbtCompound attachments = new NbtCompound();
    attachments.put(attachment.toString(), saved);
    final NbtCompound player = new NbtCompound();
    player.put(ATTACHMENTS, attachments);
    player.putString("Dimension", "minecraft:overworld");
    NbtHelper.putDataVersion(player);
    final Path folder = context.getWorld().getServer().getSavePath(WorldSavePath.PLAYERDATA);
    try {
      Files.createDirectories(folder);
      NbtIo.writeCompressed(player, folder.resolve(id + ".dat"));
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
    return TestPlayers.join(context, TestPlayerSpec.at(STAND).withId(id));
  }

  static NbtElement savedAttachment(final ServerPlayerEntity player, final Identifier attachment) {
    return player.writeNbt(new NbtCompound()).getCompound(ATTACHMENTS).get(attachment.toString());
  }
}
