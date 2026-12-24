package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.effect.HeldEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.entity.LivingEntity;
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
        .ifPresent(barrel -> remember(gun, barrel));
  }

  private static void remember(final HeldGun gun, final Vector3f barrel) {
    final boolean ownView = gun.mode().isFirstPerson();
    final Held held = new Held(gun.holder().getId(), gun.hand(), ownView);
    if (ownView) {
      final Vector4f onScreen = WorldView.onScreen(barrel);
      DRAWN.put(held, () -> WorldView.inWorld(onScreen));
    } else {
      DRAWN.put(held, () -> barrel);
    }
  }

  static Optional<Vec3d> fromCamera(final LivingEntity holder, final Hand hand) {
    return Optional.ofNullable(DRAWN.get(new Held(holder.getId(), hand, OwnView.of(holder))))
        .map(Supplier::get)
        .map(Vec3d::new);
  }

  static void forget() {
    DRAWN.clear();
  }
}
