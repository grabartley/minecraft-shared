package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.PieceScale;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import com.grahambartley.shared.gore.client.mixin.LivingEntityRendererInvoker;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class PieceModels {

  enum Source {
    RIG,
    VANILLA,
    NONE;

    static Source of(final boolean rigged, final boolean vanillaModel) {
      if (rigged) {
        return RIG;
      }
      return vanillaModel ? VANILLA : NONE;
    }
  }

  private PieceModels() {}

  public static Optional<PieceModel> of(final LivingEntity entity, final BodyPart part) {
    final Optional<RigSource> source = RigSource.of(entity);
    final EntityRenderer<?> renderer =
        MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(entity);
    return switch (Source.of(source.isPresent(), renderer instanceof LivingEntityRenderer<?, ?>)) {
      case RIG -> geo(source.get(), part);
      case VANILLA -> vanilla(entity, (LivingEntityRenderer<?, ?>) renderer, part);
      case NONE -> Optional.empty();
    };
  }

  private static Optional<PieceModel> geo(final RigSource source, final BodyPart part) {
    final RigBody rig = RigBodies.of(source.geo());
    final BakedGeoModel model = GeckoLibCache.getBakedModels().get(source.geo());
    if (model == null) {
      return Optional.empty();
    }
    return rig.part(part)
        .flatMap(
            rigPart ->
                model
                    .getBone(rigPart.bone())
                    .map(
                        bone ->
                            new GeoPiece(
                                source,
                                rig,
                                rigPart,
                                bone,
                                PieceShape.of(bone, child -> rig.anchor(child.getName())))));
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private static Optional<PieceModel> vanilla(
      final LivingEntity entity, final LivingEntityRenderer renderer, final BodyPart part) {
    final Identifier geo = PlayerRig.geo(false);
    final BakedGeoModel rig = GeckoLibCache.getBakedModels().get(geo);
    final RigBody rigBody = RigBodies.of(geo);
    final Optional<VanillaBody> found = VanillaBody.of(renderer.getModel());
    if (rig == null || found.isEmpty() || rigBody.part(part).isEmpty()) {
      return Optional.empty();
    }
    final VanillaBody body = found.get();
    final RigPart rigPart = rigBody.part(part).get();
    final LimbMesh mesh = body.piece(part);
    final MatrixStack drawn = new MatrixStack();
    ((LivingEntityRendererInvoker) renderer).gbGore$scale(entity, drawn, 1.0F);
    return Optional.of(
        new VanillaPiece(
            ModelSkins.of(entity, renderer.getTexture(entity)),
            mesh,
            PieceShape.of(mesh.bounds()),
            vanillaScale(
                drawn.peek().getPositionMatrix().getScale(new Vector3f()),
                entity.getScale(),
                body.child(entity.isBaby()),
                part),
            rigBody,
            rigPart,
            rig.getBone(rigPart.cut()),
            body.fit(part)));
  }

  static PieceScale vanillaScale(
      final Vector3f drawn,
      final float entityScale,
      final Optional<ChildScale> child,
      final BodyPart part) {
    return new PieceScale(drawn.x(), drawn.y())
        .times(entityScale)
        .times(child.map(scale -> scale.of(part)).orElse(1.0F));
  }
}
