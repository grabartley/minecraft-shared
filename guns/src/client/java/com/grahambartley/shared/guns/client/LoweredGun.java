package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.control.GunReadiness;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.item.HeldGuns;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public final class LoweredGun {

  static final int LOWER_TICKS = 3;
  static final Pose LOWERED = new Pose(0.08F, -30.0F, 30.0F, -20.0F);

  record Pose(float rise, float pitch, float yaw, float roll) {}

  private static float share;
  private static float before;

  private LoweredGun() {}

  static synchronized void tick(final MinecraftClient client) {
    before = share;
    final ClientPlayerEntity player = client.player;
    final Optional<ResolvedGun> gun =
        player == null || player.isSpectator()
            ? Optional.empty()
            : HeldGuns.main(player).filter(held -> !GunClipPlayer.sprints(held.spec()));
    if (gun.isEmpty()) {
      share = 0.0F;
      before = 0.0F;
      return;
    }
    share =
        step(share, player.isSprinting(), GunReadiness.sprintRecovery(player, gun.get().stats()));
  }

  public static synchronized float share(final float tickDelta) {
    return MathHelper.lerp(tickDelta, before, share);
  }

  public static void apply(final MatrixStack matrices, final Arm arm, final float tickDelta) {
    final float lowered = share(tickDelta);
    if (lowered <= 0.0F) {
      return;
    }
    final Pose pose = pose(lowered, arm == Arm.RIGHT);
    matrices.translate(0.0F, pose.rise(), 0.0F);
    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(pose.yaw()));
    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pose.pitch()));
    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(pose.roll()));
  }

  static Pose pose(final float lowered, final boolean rightArm) {
    final float eased = lowered * lowered * (3.0F - 2.0F * lowered);
    final float side = rightArm ? 1.0F : -1.0F;
    return new Pose(
        LOWERED.rise() * eased,
        LOWERED.pitch() * eased,
        LOWERED.yaw() * eased * side,
        LOWERED.roll() * eased * side);
  }

  static float step(final float share, final boolean sprinting, final float recovery) {
    return sprinting ? Math.min(1.0F, share + 1.0F / LOWER_TICKS) : Math.min(share, recovery);
  }

  static synchronized void reset() {
    share = 0.0F;
    before = 0.0F;
  }
}
