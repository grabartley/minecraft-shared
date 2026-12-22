package com.grahambartley.shared.guns.control;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunKeyNames;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.state.PerHolder;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ControlHints {

  public static final int PAGE_TICKS = 60;

  static final String PREFIX = "hint.gb_guns.";

  private static final AttachmentType<Boolean> SHOWN =
      AttachmentRegistry.create(
          Guns.id("controls_shown"), builder -> builder.persistent(Codec.BOOL).copyOnDeath());

  private static final PerHolder<ServerPlayerEntity, Integer> SHOWING = new PerHolder<>();

  private ControlHints() {}

  public static void register() {}

  public static void tick(final ServerPlayerEntity player) {
    if (shown(player)) {
      return;
    }
    final Optional<ResolvedGun> gun = HeldGuns.main(player);
    if (gun.isEmpty() || player.isSpectator()) {
      SHOWING.remove(player);
      return;
    }
    final int held = SHOWING.update(player, 0, ticks -> ticks + 1) - 1;
    if (held == 0) {
      player.sendMessage(shooting(gun.get().stats().flag(GunStat.KEY_RELOADS)), true);
    } else if (held == PAGE_TICKS) {
      player.sendMessage(handling(), true);
      player.setAttached(SHOWN, true);
      SHOWING.remove(player);
    }
  }

  public static boolean shown(final ServerPlayerEntity player) {
    return player.getAttachedOrElse(SHOWN, false);
  }

  static Text shooting(final boolean keyReloads) {
    return Text.translatable(
        PREFIX + "shooting",
        Text.keybind(GunKeyNames.FIRE),
        Text.keybind(GunKeyNames.USE),
        keyReloads
            ? Text.keybind(GunKeyNames.RELOAD)
            : Text.translatable(PREFIX + "hold", Text.keybind(GunKeyNames.USE)));
  }

  static Text handling() {
    return Text.translatable(
        PREFIX + "handling",
        Text.keybind(GunKeyNames.INTERACT),
        Text.keybind(GunKeyNames.INSPECT),
        Text.keybind(GunKeyNames.BASH));
  }
}
