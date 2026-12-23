package com.grahambartley.shared.guns.effect;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.fire.GunNoise;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;

public final class LightSwitch {

  static final Identifier SOUND = Guns.id("light_switch");

  private LightSwitch() {}

  public static boolean on(final ItemStack gun) {
    return gun.contains(GunComponents.LIGHT_ON);
  }

  static void set(final ItemStack gun, final boolean on) {
    if (on) {
      gun.set(GunComponents.LIGHT_ON, Unit.INSTANCE);
    } else {
      gun.remove(GunComponents.LIGHT_ON);
    }
  }

  static void flip(final List<ItemStack> lights) {
    final boolean on = lights.stream().noneMatch(LightSwitch::on);
    lights.forEach(gun -> set(gun, on));
  }

  public static boolean toggle(final LivingEntity holder) {
    final List<ItemStack> lights =
        Arrays.stream(Hand.values())
            .filter(hand -> fitted(holder, hand))
            .map(holder::getStackInHand)
            .toList();
    if (lights.isEmpty()) {
      return false;
    }
    final List<ItemStack> allowed =
        lights.stream()
            .filter(
                gun ->
                    GunEvents.MAY_HANDLE
                        .invoker()
                        .mayHandle(holder, gun, GunEvents.Handling.SWITCH_LIGHT))
            .toList();
    if (!allowed.isEmpty()) {
      flip(allowed);
      click(holder);
    }
    return true;
  }

  public static boolean fitted(final LivingEntity holder, final Hand hand) {
    return HeldEffects.of(holder, hand).light().isPresent();
  }

  public static boolean turn(final LivingEntity holder, final Hand hand, final boolean on) {
    final ItemStack gun = holder.getStackInHand(hand);
    if (!fitted(holder, hand) || on(gun) == on) {
      return false;
    }
    set(gun, on);
    click(holder);
    return true;
  }

  private static void click(final LivingEntity holder) {
    GunNoise.play(holder, Optional.of(SOUND));
  }
}
