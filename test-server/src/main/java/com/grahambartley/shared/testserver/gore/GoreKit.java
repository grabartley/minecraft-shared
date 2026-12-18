package com.grahambartley.shared.testserver.gore;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.settings.GoreSettings;
import com.grahambartley.shared.gore.settings.GoreSettingsStore;
import com.grahambartley.shared.gore.spray.SprayPayload;
import com.grahambartley.shared.testserver.TestPlayers;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.impl.networking.CommonRegisterPayload;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import net.fabricmc.fabric.impl.networking.server.ServerPlayNetworkAddon;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.common.CustomPayloadS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

final class GoreKit {

  static final String ARENA = "grahambartley_test_server:gun_arena";
  static final int START = TestPlayers.READY;

  static final GoreSettings CERTAIN = new GoreSettings(true, true, 100, 15, 50, 35, 60, 3);
  static final GoreSettings NEVER = new GoreSettings(true, true, 0, 15, 50, 35, 60, 3);

  private GoreKit() {}

  static void settings(final TestContext context, final GoreSettings settings) {
    GoreSettingsStore.save(context.getWorld().getServer(), settings);
  }

  static <T extends MobEntity> T mob(
      final TestContext context, final EntityType<T> type, final BlockPos relative) {
    final T mob = context.spawnEntity(type, relative);
    mob.setAiDisabled(true);
    mob.setLeftHanded(false);
    mob.getAttributeInstance(EntityAttributes.GENERIC_ARMOR).setBaseValue(0.0);
    return mob;
  }

  static final BlockPos FIGHTER = new BlockPos(4, 2, 2);
  static final BlockPos VICTIM = new BlockPos(4, 2, 4);
  static final float NORTH = 180.0F;

  static HuskEntity husk(final TestContext context, final float health) {
    final HuskEntity husk = mob(context, EntityType.HUSK, VICTIM);
    face(husk, NORTH);
    husk.setHealth(health);
    return husk;
  }

  static void face(final LivingEntity entity, final float yaw) {
    entity.setYaw(yaw);
    entity.setHeadYaw(yaw);
    entity.setBodyYaw(yaw);
  }

  static ServerPlayerEntity fighter(final TestContext context, final Item held) {
    final ServerPlayerEntity player = TestPlayers.join(context, FIGHTER);
    player.setStackInHand(Hand.MAIN_HAND, new ItemStack(held));
    return player;
  }

  static void aim(
      final ServerPlayerEntity player,
      final LivingEntity victim,
      final double heightShare,
      final double sideShare) {
    final Box body = victim.getBoundingBox();
    player.lookAt(
        EntityAnchorArgumentType.EntityAnchor.EYES,
        new Vec3d(
            victim.getX() + sideShare * body.getLengthX() / 2.0,
            body.minY + heightShare * body.getLengthY(),
            body.minZ + 0.01));
  }

  static DamageSource blowFrom(final LivingEntity attacker) {
    return attacker instanceof ServerPlayerEntity player
        ? attacker.getDamageSources().playerAttack(player)
        : attacker.getDamageSources().mobAttack(attacker);
  }

  static void hit(final LivingEntity victim, final DamageSource source, final float amount) {
    victim.timeUntilRegen = 0;
    victim.damage(source, amount);
  }

  static int run(final TestContext context, final String command) {
    final MinecraftServer server = context.getWorld().getServer();
    try {
      return server.getCommandManager().getDispatcher().execute(command, server.getCommandSource());
    } catch (final CommandSyntaxException error) {
      throw new IllegalStateException(command, error);
    }
  }

  static void cut(final TestContext context, final LivingEntity entity, final String part) {
    context.assertEquals(
        run(context, "gore body cut " + entity.getUuidAsString() + " " + part),
        1,
        "the bodies /gore body cut " + part + " cuts");
  }

  static boolean whole(final LivingEntity entity) {
    return Bodies.state(entity).whole();
  }

  static void hearsSprays(final ServerPlayerEntity player) {
    final ServerPlayNetworkAddon addon = ServerNetworkingImpl.getAddon(player.networkHandler);
    addon.onCommonVersionPacket(1);
    addon.onCommonRegisterPacket(
        new CommonRegisterPayload(
            1, CommonRegisterPayload.PLAY_PHASE, Set.of(SprayPayload.ID.id())));
  }

  static List<SprayPayload> sprays(final ServerPlayerEntity player) {
    return TestPlayers.sent(player).stream()
        .filter(CustomPayloadS2CPacket.class::isInstance)
        .map(packet -> ((CustomPayloadS2CPacket) packet).payload())
        .filter(SprayPayload.class::isInstance)
        .map(SprayPayload.class::cast)
        .toList();
  }

  static void expectPace(
      final TestContext context,
      final double actual,
      final double base,
      final double pace,
      final String why) {
    context.assertTrue(
        Math.abs(actual / base - pace) <= Math.ulp(1.0F),
        why + ": expected " + pace + " of " + base + " but was " + actual / base);
  }

  static void finish(final TestContext context, final ServerPlayerEntity... players) {
    settings(context, GoreSettings.DEFAULT);
    context.getWorld().getServer().setPvpEnabled(false);
    TestPlayers.finish(context, players);
  }
}
