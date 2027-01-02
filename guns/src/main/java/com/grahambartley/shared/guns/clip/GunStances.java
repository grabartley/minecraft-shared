package com.grahambartley.shared.guns.clip;

import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.fire.Ticks;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.rule.Steadiness;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class GunStances {

  static final int STILL_TICKS = 3;

  private static final class Seen {
    private final HandStance main = new HandStance(Hand.MAIN_HAND);
    private final HandStance off = new HandStance(Hand.OFF_HAND);
    private int slot = -1;
    private Item mainItem;
    private Item offItem;
    private Vec3d at;
    private long movedAt = Ticks.NEVER;
  }

  private static final PerHolder<PlayerEntity, Seen> SEEN = new PerHolder<>();

  private GunStances() {}

  static boolean isNew(final PlayerEntity player) {
    return SEEN.get(player).isEmpty();
  }

  public static void follow(
      final PlayerEntity player,
      final boolean aimed,
      final boolean steady,
      final ClipOutput output) {
    final Seen seen = SEEN.update(player, new Seen(), same -> same);
    final int slot = player.getInventory().selectedSlot;
    final Item mainItem = player.getMainHandStack().getItem();
    final Item offItem = player.getOffHandStack().getItem();
    final boolean mainDrawn = slot != seen.slot || mainItem != seen.mainItem;
    final boolean offDrawn = offItem != seen.offItem;
    seen.slot = slot;
    seen.mainItem = mainItem;
    seen.offItem = offItem;
    final boolean walking = walking(player, seen);
    seen.main.follow(held(player, Hand.MAIN_HAND, aimed, steady, walking), mainDrawn, output);
    seen.off.follow(held(player, Hand.OFF_HAND, false, false, walking), offDrawn, output);
  }

  private static boolean walking(final PlayerEntity player, final Seen seen) {
    final long now = player.getWorld().getTime();
    final Vec3d at = player.getPos();
    if (seen.at != null
        && !player.hasVehicle()
        && Steadiness.moving(at.subtract(seen.at).horizontalLength())) {
      seen.movedAt = now;
    }
    seen.at = at;
    return now - seen.movedAt < STILL_TICKS;
  }

  private static Optional<HandStance.Held> held(
      final PlayerEntity player,
      final Hand hand,
      final boolean aimed,
      final boolean steady,
      final boolean walking) {
    if (!player.isAlive() || player.isSpectator()) {
      return Optional.empty();
    }
    final ItemStack stack = player.getStackInHand(hand);
    return ResolvedGun.of(player, hand, stack)
        .map(
            gun ->
                new HandStance.Held(
                    gun.spec(),
                    grip(player, hand),
                    gun.stats().integer(GunStat.DRAW_TICKS),
                    HeldGuns.aimTicks(gun),
                    new Stance(
                        GunReadiness.lowered(player, gun.stats(), HandStance.RAISE_TICKS),
                        aimed,
                        walking,
                        steady,
                        !GunComponents.state(stack).chambered())));
  }

  static ClipHand grip(final PlayerEntity player, final Hand hand) {
    return player.getStackInHand(ResolvedGun.other(hand)).isEmpty()
        ? ClipHand.of(hand)
        : ClipHand.only(hand);
  }
}
