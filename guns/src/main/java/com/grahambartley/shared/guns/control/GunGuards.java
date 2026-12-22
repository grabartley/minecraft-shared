package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.item.HeldGuns;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;

public final class GunGuards {

  private GunGuards() {}

  public static void register() {
    AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> guarded(player));
    AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> guarded(player));
    UseBlockCallback.EVENT.register((player, world, hand, hit) -> guarded(player));
    UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> guarded(player));
  }

  static ActionResult guarded(final PlayerEntity player) {
    return HeldGuns.inMainHand(player) && !player.isSpectator()
        ? ActionResult.FAIL
        : ActionResult.PASS;
  }
}
