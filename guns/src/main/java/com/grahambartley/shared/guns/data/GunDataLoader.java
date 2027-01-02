package com.grahambartley.shared.guns.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.grahambartley.shared.datafiles.api.DataFiles;
import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunStat;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GunDataLoader implements SimpleSynchronousResourceReloadListener {

  public static final String GUNS = "guns";
  public static final String AMMO = "gun_ammo";
  public static final String MODS = "gun_mods";

  private static final String OLD_MAGAZINES = "magazines";
  private static final List<String> STAT_FIELDS = List.of("stats", "crowded", "changes");
  private static final String INSTEAD =
      "Set capacity on the gun, and change capacity in the file of each magazine gun mod";

  private static final Logger LOGGER = LoggerFactory.getLogger(Guns.MOD_ID);

  @Override
  public Identifier getFabricId() {
    return Guns.id("gun_data");
  }

  @Override
  public void reload(final ResourceManager manager) {
    final DataFiles files = files(LOGGER::error);
    GunDefinitions.loaded(
        read(
            files.json(manager, GUNS),
            files.json(manager, AMMO),
            files.json(manager, MODS),
            LOGGER::error));
  }

  public static GunData read(
      final Map<Identifier, JsonElement> guns,
      final Map<Identifier, JsonElement> ammo,
      final Map<Identifier, JsonElement> mods,
      final Consumer<String> problems) {
    guns.forEach((id, json) -> outdated(id, json, problems));
    ammo.forEach((id, json) -> outdated(id, json, problems));
    mods.forEach((id, json) -> outdated(id, json, problems));
    final DataFiles files = files(problems);
    return new GunData(
        files.decoded(guns, GunSpec.CODEC),
        files.decoded(ammo, AmmoSpec.CODEC),
        files.decoded(mods, ModSpec.CODEC));
  }

  private static DataFiles files(final Consumer<String> problems) {
    return new DataFiles("gun data", problems);
  }

  private static void outdated(
      final Identifier id, final JsonElement json, final Consumer<String> problems) {
    if (!(json instanceof JsonObject file)) {
      return;
    }
    if (file.has(OLD_MAGAZINES)) {
      problems.accept(
          "Gun data " + id + " sets " + OLD_MAGAZINES + ", which does nothing now. " + INSTEAD);
    }
    STAT_FIELDS.stream()
        .map(file::get)
        .filter(JsonObject.class::isInstance)
        .flatMap(stats -> ((JsonObject) stats).keySet().stream())
        .filter(GunStat::removed)
        .forEach(
            stat ->
                problems.accept(
                    "Gun data " + id + " sets " + stat + ", which does nothing now. " + INSTEAD));
  }
}
