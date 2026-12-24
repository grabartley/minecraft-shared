package com.grahambartley.shared.grapple.client.rope;

import com.grahambartley.shared.grapple.client.api.GrappleRope;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class RopeStart {

  private static final double PIXELS = 16.0;

  private RopeStart() {}

  static Vec3d of(
      final WorldRenderContext context, final PlayerEntity player, final GrappleRope rope) {
    final boolean firstPerson = isOwnView(player);
    final Hand hand = handOf(player, rope.start());
    final Arm arm = armOf(player, hand);
    final Vector3f onModel = onModel(player, rope.start(), hand, arm, firstPerson);
    return HeldViews.of(player, arm, firstPerson)
        .map(view -> firstPerson ? throughHand(context, view, onModel) : beside(view, onModel))
        .map(seen -> context.camera().getPos().add(new Vec3d(seen)))
        .orElseGet(() -> BareHand.at(context, player, arm, firstPerson));
  }

  private static boolean isOwnView(final PlayerEntity player) {
    final MinecraftClient client = MinecraftClient.getInstance();
    return client.getCameraEntity() == player && client.options.getPerspective().isFirstPerson();
  }

  private static Hand handOf(final PlayerEntity player, final GrappleRope.Start start) {
    return switch (start) {
      case GrappleRope.FromHand(final Hand hand) -> hand;
      case GrappleRope.FromItem(final Item item, final Vec3d ignored) ->
          !player.getMainHandStack().isOf(item) && player.getOffHandStack().isOf(item)
              ? Hand.OFF_HAND
              : Hand.MAIN_HAND;
    };
  }

  private static Arm armOf(final PlayerEntity player, final Hand hand) {
    return hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
  }

  private static Vector3f onModel(
      final PlayerEntity player,
      final GrappleRope.Start start,
      final Hand hand,
      final Arm arm,
      final boolean firstPerson) {
    final ItemStack stack = player.getStackInHand(hand);
    if (!(start instanceof GrappleRope.FromItem(final Item item, final Vec3d point))
        || !stack.isOf(item)) {
      return new Vector3f();
    }
    final ModelTransformationMode mode = modeOf(arm, firstPerson);
    final MatrixStack matrices = new MatrixStack();
    MinecraftClient.getInstance()
        .getItemRenderer()
        .getModel(stack, player.getWorld(), player, player.getId() + mode.ordinal())
        .getTransformation()
        .getTransformation(mode)
        .apply(arm == Arm.LEFT, matrices);
    matrices.translate(-0.5F, -0.5F, -0.5F);
    return matrices
        .peek()
        .getPositionMatrix()
        .transformPosition(point.multiply(1.0 / PIXELS).toVector3f());
  }

  private static ModelTransformationMode modeOf(final Arm arm, final boolean firstPerson) {
    if (arm == Arm.LEFT) {
      return firstPerson
          ? ModelTransformationMode.FIRST_PERSON_LEFT_HAND
          : ModelTransformationMode.THIRD_PERSON_LEFT_HAND;
    }
    return firstPerson
        ? ModelTransformationMode.FIRST_PERSON_RIGHT_HAND
        : ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
  }

  private static Vector3f beside(final Matrix4fc view, final Vector3f onModel) {
    return view.transformPosition(new Vector3f(onModel));
  }

  private static Vector3f throughHand(
      final WorldRenderContext context, final Matrix4fc view, final Vector3f onModel) {
    final Camera camera = context.camera();
    return ScreenPoint.of(view.transform(new Vector4f(onModel, 1.0F)))
        .under(
            new Matrix4f(context.projectionMatrix()).mul(context.positionMatrix()),
            camera.getHorizontalPlane());
  }
}
