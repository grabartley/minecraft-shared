package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.learn.LearnSkillPayload;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.codec.PacketCodecs;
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

  static AttachmentType<Boolean> syncedSwitch(final Identifier id) {
    return AttachmentRegistry.create(
        id,
        builder ->
            builder
                .persistent(Codec.BOOL)
                .copyOnDeath()
                .syncWith(PacketCodecs.BOOL.cast(), AttachmentSyncPredicate.targetOnly()));
  }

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
    final NbtCompound player = withAttachment(new NbtCompound(), attachment, saved);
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

  static NbtCompound withAttachment(
      final NbtCompound entity, final Identifier attachment, final NbtElement saved) {
    final NbtCompound attachments = new NbtCompound();
    attachments.put(attachment.toString(), saved);
    entity.put(ATTACHMENTS, attachments);
    return entity;
  }

  static NbtElement savedAttachment(final Entity entity, final Identifier attachment) {
    return entity.writeNbt(new NbtCompound()).getCompound(ATTACHMENTS).get(attachment.toString());
  }
}
