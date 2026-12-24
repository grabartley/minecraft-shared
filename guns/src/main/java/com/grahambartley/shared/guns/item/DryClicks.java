package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.clip.GunActions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.state.PerHolder;
import java.util.Map;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public final class DryClicks {

  private static final Map<Hand, PerHolder<LivingEntity, ItemStack>> CLICKED =
      Map.of(Hand.MAIN_HAND, new PerHolder<>(), Hand.OFF_HAND, new PerHolder<>());

  private DryClicks() {}

  public static void click(
      final LivingEntity holder, final Hand hand, final ItemStack gun, final GunSpec spec) {
    GunActions.dryClick(holder, hand, spec);
    CLICKED.get(hand).put(holder, gun);
  }

  public static boolean clicked(final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return CLICKED.get(hand).get(holder).filter(clicked -> clicked == gun).isPresent();
  }

  public static void forget(final LivingEntity holder, final Hand hand) {
    CLICKED.get(hand).remove(holder);
  }
}
