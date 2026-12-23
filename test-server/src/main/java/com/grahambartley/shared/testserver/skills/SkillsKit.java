package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PowerHeading;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillTree;
import com.grahambartley.shared.skills.bar.PlacePowerPayload;
import com.grahambartley.shared.skills.learn.LearnSkillPayload;
import com.grahambartley.shared.skills.power.UsePowerPayload;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;

final class SkillsKit {

  static final String ARENA = "gb_test_server:gun_arena";
  static final BlockPos STAND = new BlockPos(4, 2, 4);
  static final int LOAD = 1;
  private static final int PERMISSION_LEVEL = 2;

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

  static LiteralArgumentBuilder<ServerCommandSource> toggle(
      final String name, final Consumer<ServerPlayerEntity> change) {
    return CommandManager.literal(name)
        .requires(source -> source.hasPermissionLevel(PERMISSION_LEVEL))
        .executes(
            command -> {
              change.accept(command.getSource().getPlayerOrThrow());
              return 1;
            });
  }

  static ServerPlayerEntity join(final TestContext context) {
    return TestPlayers.join(context, TestPlayerSpec.at(STAND).withoutJoinProtection());
  }

  static void ask(final ServerPlayerEntity player, final Identifier skill, final int rank) {
    player.networkHandler.onCustomPayload(
        new CustomPayloadC2SPacket(new LearnSkillPayload(skill, rank)));
  }

  static void press(final ServerPlayerEntity player, final SkillPool pool, final int slot) {
    player.networkHandler.onCustomPayload(
        new CustomPayloadC2SPacket(new UsePowerPayload(pool.id(), slot, PowerHeading.FORWARD)));
  }

  static void place(
      final ServerPlayerEntity player,
      final SkillPool pool,
      final int slot,
      final Identifier skill) {
    player.networkHandler.onCustomPayload(
        new CustomPayloadC2SPacket(
            new PlacePowerPayload(pool.id(), slot, Optional.ofNullable(skill))));
  }

  static void teach(
      final TestContext context, final ServerPlayerEntity player, final Identifier... skills) {
    for (final Identifier skill : skills) {
      PlayerSkills.givePoints(player, poolOf(player, skill), 1);
      context.assertEquals(
          PlayerSkills.learn(player, skill), Optional.empty(), "the refusal of " + skill);
    }
  }

  private static SkillPool poolOf(final ServerPlayerEntity player, final Identifier skill) {
    final SkillData data = SkillData.of(player.getWorld());
    return data.skill(skill)
        .flatMap(data::treeOf)
        .map(SkillTree::pool)
        .flatMap(SkillPool::find)
        .orElseThrow();
  }

  static HuskEntity husk(final TestContext context, final BlockPos at) {
    final HuskEntity husk = context.spawnEntity(EntityType.HUSK, at);
    husk.setAiDisabled(true);
    return husk;
  }

  static ServerPlayerEntity joinWithSave(
      final TestContext context, final Identifier attachment, final NbtElement saved) {
    return joinWithSaves(context, Map.of(attachment, saved));
  }

  static ServerPlayerEntity joinWithSaves(
      final TestContext context, final Map<Identifier, NbtElement> saved) {
    final UUID id = UUID.randomUUID();
    final NbtCompound player = withAttachments(new NbtCompound(), saved);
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
    return withAttachments(entity, Map.of(attachment, saved));
  }

  private static NbtCompound withAttachments(
      final NbtCompound entity, final Map<Identifier, NbtElement> saved) {
    final NbtCompound attachments = new NbtCompound();
    saved.forEach((id, value) -> attachments.put(id.toString(), value));
    entity.put(ATTACHMENTS, attachments);
    return entity;
  }

  static NbtElement savedAttachment(final Entity entity, final Identifier attachment) {
    return entity.writeNbt(new NbtCompound()).getCompound(ATTACHMENTS).get(attachment.toString());
  }
}
