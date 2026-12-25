package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.rule.Wear;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Optional;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.ItemStack;

public final class GunBarOverlay {

  static final int BACK = 0xFF000000;
  static final int CHARGE = 0xFFB8B0A0;
  static final int WEAR = 0xFF6B4A2E;
  static final int Z = 200;
  static final int MARKS = 5;
  static final int BAR_WIDTH = 13;

  private GunBarOverlay() {}

  public static void draw(
      final DrawContext context, final ItemStack stack, final int x, final int y) {
    if (!(stack.getItem() instanceof GunItem gun)) {
      return;
    }
    final GunData data = GunDefinitions.client();
    final Optional<GunSpec> spec = data.gun(gun.gun());
    if (spec.isEmpty()) {
      return;
    }
    final GunState state = GunComponents.state(stack);
    final GunStats stats =
        StatChanges.apply(
            spec.get().stats(), ResolvedGun.changes(data, gun.gun(), spec.get(), state, false));
    context.getMatrices().push();
    context.getMatrices().translate(0.0F, 0.0F, Z);
    if (spec.get().charge().isPresent()) {
      final int marks = marks(state.charge(), stats.integer(GunStat.CHARGE_SHOTS));
      for (int mark = 0; mark < marks; mark++) {
        final int left = x + 2 + mark * 3;
        context.fill(RenderLayer.getGuiOverlay(), left, y + 15, left + 2, y + 16, CHARGE);
      }
    }
    final Wear wear = Wear.of(stats);
    final int worn = wear.wears() ? wornWidth(wear.share(state.wear())) : 0;
    if (worn > 0) {
      context.fill(RenderLayer.getGuiOverlay(), x + 2, y + 11, x + 15, y + 13, BACK);
      context.fill(RenderLayer.getGuiOverlay(), x + 2, y + 11, x + 2 + worn, y + 12, WEAR);
    }
    context.getMatrices().pop();
  }

  static int marks(final int charge, final int chargeShots) {
    if (charge <= 0 || chargeShots <= 0) {
      return 0;
    }
    return Math.min(MARKS, (int) Math.ceil(MARKS * charge / (double) chargeShots));
  }

  static int wornWidth(final double share) {
    return (int) Math.round(BAR_WIDTH * Math.clamp(share, 0.0, 1.0));
  }
}
