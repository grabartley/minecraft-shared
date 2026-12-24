package com.grahambartley.shared.grapple.client.rope;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public final class HeldViews {

  private static final Map<Key, Matrix4fc> VIEWS = new HashMap<>();
  private static final float FIST_ASIDE = 6.0F / 16.0F;
  private static final float FIST_DOWN = 11.0F / 16.0F;

  private HeldViews() {}

  public static void see(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices) {
    if (!(holder instanceof PlayerEntity) || stack.isEmpty() || !isInHand(mode)) {
      return;
    }
    VIEWS.put(
        new Key(holder.getId(), leftHanded ? Arm.LEFT : Arm.RIGHT, mode.isFirstPerson()),
        mode.isFirstPerson()
            ? onScreen(matrices)
            : new Matrix4f(matrices.peek().getPositionMatrix()));
  }

  public static void seeBareArm(
      final PlayerEntity player, final Arm arm, final MatrixStack matrices) {
    final float side = arm == Arm.RIGHT ? 1.0F : -1.0F;
    VIEWS.put(
        new Key(player.getId(), arm, true),
        onScreen(matrices).translate(-side * FIST_ASIDE, FIST_DOWN, 0.0F));
  }

  static Optional<Matrix4fc> of(
      final PlayerEntity player, final Arm arm, final boolean firstPerson) {
    return Optional.ofNullable(VIEWS.get(new Key(player.getId(), arm, firstPerson)));
  }

  public static void clear() {
    VIEWS.clear();
  }

  private static Matrix4f onScreen(final MatrixStack matrices) {
    return new Matrix4f(RenderSystem.getProjectionMatrix())
        .mul(RenderSystem.getModelViewMatrix())
        .mul(matrices.peek().getPositionMatrix());
  }

  private static boolean isInHand(final ModelTransformationMode mode) {
    return mode.isFirstPerson()
        || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
        || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
  }

  private record Key(int playerId, Arm arm, boolean firstPerson) {}
}
