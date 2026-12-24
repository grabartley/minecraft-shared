package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.effect.HeldEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class LaserMuzzles {

  private record Held(int holder, Hand hand, boolean ownView) {}

  private static final Map<Held, Supplier<Vector3f>> DRAWN = new HashMap<>();

  private LaserMuzzles() {}

  public static void inHand(final HeldGun gun) {
    if (!(gun.stack().getItem() instanceof GunItem item)
        || !WorldView.shows(gun)
        || HeldEffects.of(gun.holder(), gun.hand()).laser().isEmpty()) {
      return;
    }
    final Optional<Vec3d> pixels =
        GunDefinitions.of(gun.holder().getWorld())
            .gun(item.gun())
            .flatMap(spec -> spec.looks().barrel());
    gun.barrel(gun.holder().getId(), gun.hand() == Hand.MAIN_HAND, pixels)
        .ifPresent(
            barrel ->
                remember(
                    gun.holder().getId(),
                    gun.hand(),
                    gun.mode().isFirstPerson(),
                    fromCamera(gun, barrel)));
  }

  private static Supplier<Vector3f> fromCamera(final HeldGun gun, final Vector3f barrel) {
    if (!gun.mode().isFirstPerson()) {
      return () -> barrel;
    }
    final Vector4f onScreen = WorldView.onScreen(barrel);
    return () -> WorldView.inWorld(onScreen);
  }

  static void remember(
      final int holder, final Hand hand, final boolean ownView, final Supplier<Vector3f> barrel) {
    DRAWN.put(new Held(holder, hand, ownView), barrel);
  }

  static Optional<Vec3d> fromCamera(final int holder, final Hand hand, final boolean ownView) {
    return Optional.ofNullable(DRAWN.get(new Held(holder, hand, ownView)))
        .map(Supplier::get)
        .map(Vec3d::new);
  }

  static void forget() {
    DRAWN.clear();
  }
}
