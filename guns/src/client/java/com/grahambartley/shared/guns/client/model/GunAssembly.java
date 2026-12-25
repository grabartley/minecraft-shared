package com.grahambartley.shared.guns.client.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

record GunAssembly(List<Part> parts, Map<Identifier, Identifier> textures, Vec3d muzzleMove) {

  record Part(Identifier model, Vec3d move, boolean standard) {}

  static final Vec3d MIDDLE = new Vec3d(8.0, 8.0, 8.0);

  static GunAssembly of(
      final Identifier gun, final GunModel model, final Map<String, GunModModel> fitted) {
    final Map<String, GunModModel> mods = new TreeMap<>(fitted);
    final Map<Identifier, Identifier> textures = new HashMap<>();
    mods.values().forEach(mod -> textures.putAll(mod.textures()));
    Vec3d barrelMove = Vec3d.ZERO;
    Vec3d muzzleMove = Vec3d.ZERO;
    for (final Map.Entry<String, GunModModel> mod : mods.entrySet()) {
      final GunModel.SlotPlace place = model.slots().get(mod.getKey());
      if (place != null) {
        final Vec3d moved = mod.getValue().on(gun).muzzleMove();
        muzzleMove = muzzleMove.add(moved);
        barrelMove = place.onMuzzle() ? barrelMove : barrelMove.add(moved);
      }
    }
    final List<Part> parts = new ArrayList<>();
    for (final Map.Entry<String, GunModel.SlotPlace> slot : model.slots().entrySet()) {
      final GunModel.SlotPlace place = slot.getValue();
      final Vec3d move =
          place.at().subtract(MIDDLE).add(place.onMuzzle() ? barrelMove : Vec3d.ZERO);
      final GunModModel mod = mods.get(slot.getKey());
      if (mod != null && mod.on(gun).model().isPresent()) {
        parts.add(new Part(mod.on(gun).model().get(), move, false));
      } else {
        place.standard().ifPresent(standard -> parts.add(new Part(standard, move, true)));
      }
    }
    return new GunAssembly(List.copyOf(parts), Map.copyOf(textures), muzzleMove);
  }
}
