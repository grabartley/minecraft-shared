package com.grahambartley.shared.gore.client.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;

public final class ModelSkins {

  public record Skin(Identifier texture, int colour) {}

  static final int WHITE = -1;

  private static final Map<Entity, SkinFrames> FRAMES = new WeakHashMap<>();

  private ModelSkins() {}

  public static void begin(final Entity entity, final EntityModel<?> model) {
    FRAMES.computeIfAbsent(entity, key -> new SkinFrames()).begin(model);
  }

  public static void add(
      final Entity entity, final EntityModel<?> model, final Identifier texture, final int colour) {
    final SkinFrames frames = FRAMES.get(entity);
    if (frames != null) {
      frames.add(model, new Skin(texture, colour));
    }
  }

  public static List<Skin> of(final Entity entity, final Identifier texture) {
    final SkinFrames frames = FRAMES.get(entity);
    return over(texture, frames == null ? List.of() : frames.drawn());
  }

  static List<Skin> over(final Identifier texture, final List<Skin> layers) {
    final List<Skin> skins = new ArrayList<>();
    skins.add(new Skin(texture, WHITE));
    skins.addAll(layers);
    return List.copyOf(skins);
  }
}
