package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;

public final class ModDrops {

  static final SoundEvent FITTED = SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE;
  static final SoundEvent REFUSED = SoundEvents.BLOCK_DISPENSER_FAIL;
  static final float VOLUME = 0.8F;
  static final float FITTED_PITCH = 1.6F;
  static final float REFUSED_PITCH = 1.0F;

  private ModDrops() {}

  public static boolean drop(
      final PlayerEntity player,
      final ItemStack gun,
      final ItemStack cursor,
      final StackReference cursorReference) {
    final GunData data = GunDefinitions.of(player.getWorld());
    if (!(gun.getItem() instanceof GunItem item)
        || data.gun(item.gun()).isEmpty()
        || data.modFor(cursor).isEmpty()) {
      return false;
    }
    if (!GunEvents.MAY_HANDLE.invoker().mayHandle(player, gun, GunEvents.Handling.FIT_MOD)) {
      player.playSound(REFUSED, VOLUME, REFUSED_PITCH);
      return true;
    }
    final Optional<ItemStack> replaced = GunMods.fit(player, gun, cursor);
    if (replaced.isEmpty()) {
      player.playSound(REFUSED, VOLUME, REFUSED_PITCH);
      GunEvents.MOD_REFUSED
          .invoker()
          .refused(player, gun, cursor, reason(cursor, GunMods.gunsFitting(data, cursor)));
      return true;
    }
    cursor.decrement(1);
    if (cursor.isEmpty()) {
      cursorReference.set(replaced.get());
    } else if (!replaced.get().isEmpty()) {
      player.getInventory().offerOrDrop(replaced.get());
    }
    player.playSound(FITTED, VOLUME, FITTED_PITCH);
    return true;
  }

  static Text reason(final ItemStack mod, final List<Text> guns) {
    return guns.isEmpty()
        ? Text.translatable(GunTooltip.PREFIX + "mod_fits_nothing", mod.getName())
        : Text.translatable(
            GunTooltip.PREFIX + "mod_refused", mod.getName(), Texts.join(guns, Text.literal(", ")));
  }
}
