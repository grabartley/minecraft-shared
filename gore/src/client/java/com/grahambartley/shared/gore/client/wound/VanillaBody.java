package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.HumanoidParts;
import com.grahambartley.shared.gore.client.mixin.AnimalModelAccessor;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;

public final class VanillaBody {

  private static final int SKIN_SIZE = 64;
  private static final Map<EntityModel<?>, Optional<VanillaBody>> BODIES = new WeakHashMap<>();
  private static VanillaBody widePlayer;

  private final HumanoidParts parts;
  private final Optional<ChildScale> child;
  private final Map<BodyPart, LimbMesh> stumps = new EnumMap<>(BodyPart.class);
  private final Map<BodyPart, LimbMesh> pieces = new EnumMap<>(BodyPart.class);
  private final Map<BodyPart, LimbMesh.Bounds> limbs = new EnumMap<>(BodyPart.class);
  private final Map<BodyPart, LimbFit> fits = new EnumMap<>(BodyPart.class);

  VanillaBody(final HumanoidParts parts, final Optional<ChildScale> child) {
    this.parts = parts;
    this.child = child;
  }

  public static Optional<VanillaBody> of(final EntityModel<?> model) {
    return BODIES.computeIfAbsent(
        model, key -> HumanoidParts.of(key).map(parts -> new VanillaBody(parts, childScale(key))));
  }

  private static Optional<ChildScale> childScale(final EntityModel<?> model) {
    return model instanceof AnimalModelAccessor animal
        ? Optional.of(
            ChildScale.of(
                animal.grahambartleyGore$headScaled(),
                animal.grahambartleyGore$invertedChildHeadScale(),
                animal.grahambartleyGore$invertedChildBodyScale(),
                animal.grahambartleyGore$childBodyYOffset()))
        : Optional.empty();
  }

  private static VanillaBody widePlayer() {
    if (widePlayer == null) {
      final ModelPart root =
          TexturedModelData.of(
                  PlayerEntityModel.getTexturedModelData(Dilation.NONE, false),
                  SKIN_SIZE,
                  SKIN_SIZE)
              .createModel();
      widePlayer =
          new VanillaBody(
              HumanoidParts.biped(new PlayerEntityModel<>(root, false)), Optional.empty());
    }
    return widePlayer;
  }

  public HumanoidParts parts() {
    return parts;
  }

  public Optional<ChildScale> child(final boolean baby) {
    return baby ? child : Optional.empty();
  }

  public LimbMesh stump(final BodyPart part) {
    return stumps.computeIfAbsent(part, key -> LimbMesh.atRest(List.of(parts.limb(key))).stump());
  }

  public LimbMesh piece(final BodyPart part) {
    return pieces.computeIfAbsent(
        part,
        key -> {
          final List<ModelPart> drawn = new ArrayList<>();
          drawn.add(parts.limb(key));
          drawn.addAll(parts.layers(key));
          return LimbMesh.atRest(drawn).toRig();
        });
  }

  public LimbFit fit(final BodyPart part) {
    if (part == BodyPart.HEAD) {
      return LimbFit.NONE;
    }
    return fits.computeIfAbsent(part, key -> LimbFit.of(widePlayer().limb(key), limb(key)));
  }

  private LimbMesh.Bounds limb(final BodyPart part) {
    return limbs.computeIfAbsent(
        part, key -> LimbMesh.atRest(List.of(parts.limb(key))).toRig().bounds());
  }
}
