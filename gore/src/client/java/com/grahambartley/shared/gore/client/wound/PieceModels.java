package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.ModelSkins;
import com.grahambartley.shared.gore.client.mixin.LivingEntityRendererInvoker;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public final class PieceModels {

  private PieceModels() {}

  public static Optional<PieceModel> of(final LivingEntity entity, final BodyPart part) {
    final Optional<RigSource> source = RigSource.of(entity);
    if (source.isPresent()) {
      return geo(source.get(), part);
    }
    if (MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(entity)
        instanceof LivingEntityRenderer<?, ?> renderer) {
      return vanilla(entity, renderer, part);
    }
    return Optional.empty();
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
    ((LivingEntityRendererInvoker) renderer).grahambartleyGore$scale(entity, drawn, 1.0F);
    final Vector3f scale = drawn.peek().getPositionMatrix().getScale(new Vector3f());
    final List<ModelSkins.Skin> skins = new ArrayList<>();
    skins.add(new ModelSkins.Skin(renderer.getTexture(entity), -1));
    skins.addAll(ModelSkins.of(entity));
    return Optional.of(
        new VanillaPiece(
            skins,
            mesh,
            PieceShape.of(mesh.bounds()),
            new PieceScale(scale.x(), scale.y()).times(entity.getScale()),
            rigBody,
            rigPart,
            rig.getBone(rigPart.cut()),
            body.fit(part)));
  }
}
