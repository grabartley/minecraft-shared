package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.item.Carried;
import com.grahambartley.shared.guns.item.GunTooltip;
import com.grahambartley.shared.guns.item.GunUse;
import com.grahambartley.shared.guns.item.ModDrops;
import com.grahambartley.shared.guns.reload.Charging;
import com.grahambartley.shared.guns.reload.HandLoading;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class GunItem extends RangedWeaponItem {

  private final Identifier gun;

  public GunItem(final Identifier gun, final Settings settings) {
    super(settings);
    this.gun = gun;
  }

  public Identifier gun() {
    return gun;
  }

  @Override
  public Predicate<ItemStack> getProjectiles() {
    final Optional<GunSpec> spec = GunDefinitions.server().gun(gun);
    return stack -> spec.map(found -> found.ammo().matches(stack)).orElse(false);
  }

  @Override
  public int getRange() {
    return GunDefinitions.server()
        .gun(gun)
        .map(spec -> spec.stats().integer(GunStat.TRUE_RANGE))
        .orElse((int) GunStat.TRUE_RANGE.defaultValue());
  }

  @Override
  public TypedActionResult<ItemStack> use(
      final World world, final PlayerEntity user, final Hand hand) {
    return GunUse.use(world, user, hand);
  }

  @Override
  public boolean canRepair(final ItemStack stack, final ItemStack ingredient) {
    return GunDefinitions.server()
        .gun(gun)
        .or(() -> GunDefinitions.client().gun(gun))
        .map(spec -> spec.repairedBy(ingredient))
        .orElse(false);
  }

  @Override
  public boolean canMine(
      final BlockState state, final World world, final BlockPos pos, final PlayerEntity miner) {
    return false;
  }

  @Override
  public boolean allowComponentsUpdateAnimation(
      final PlayerEntity player,
      final Hand hand,
      final ItemStack oldStack,
      final ItemStack newStack) {
    return false;
  }

  @Override
  public int getMaxUseTime(final ItemStack stack, final LivingEntity user) {
    return GunUse.TICKS;
  }

  @Override
  public UseAction getUseAction(final ItemStack stack) {
    return UseAction.NONE;
  }

  @Override
  public void usageTick(
      final World world, final LivingEntity user, final ItemStack stack, final int remaining) {
    GunUse.tick(world, user, stack, GunUse.TICKS - remaining);
  }

  @Override
  public void onStoppedUsing(
      final ItemStack stack, final World world, final LivingEntity user, final int remaining) {
    GunUse.stopped(world, user);
  }

  @Override
  public void inventoryTick(
      final ItemStack stack,
      final World world,
      final Entity entity,
      final int slot,
      final boolean selected) {
    if (entity instanceof LivingEntity holder) {
      Carried.tick(holder, stack);
    }
  }

  @Override
  public boolean onClicked(
      final ItemStack stack,
      final ItemStack cursor,
      final Slot slot,
      final ClickType click,
      final PlayerEntity player,
      final StackReference cursorReference) {
    if (cursor.isEmpty() || !slot.canTakePartial(player)) {
      return false;
    }
    if (click == ClickType.RIGHT
        && (Charging.fill(player, stack, cursor) || HandLoading.fill(player, stack, cursor))) {
      return true;
    }
    return ModDrops.drop(player, stack, cursor, cursorReference);
  }

  @Override
  public void appendTooltip(
      final ItemStack stack,
      final TooltipContext context,
      final List<Text> tooltip,
      final TooltipType type) {
    tooltip.addAll(GunTooltip.of(gun, stack));
  }

  @Override
  protected void shoot(
      final LivingEntity shooter,
      final ProjectileEntity projectile,
      final int index,
      final float speed,
      final float divergence,
      final float yaw,
      @Nullable final LivingEntity target) {
    projectile.setVelocity(
        shooter, shooter.getPitch(), shooter.getYaw() + yaw, 0.0F, speed, divergence);
  }
}
