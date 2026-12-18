package com.grahambartley.shared.structures.template;

import static com.grahambartley.shared.structures.template.BlockState.AIR;
import static com.grahambartley.shared.structures.template.BlockState.MC;

import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Template {

  public static final String EMPTY = MC + "empty";

  private final String namespace;
  private final String path;
  private int sizeX;
  private int sizeY;
  private int sizeZ;
  private final Map<Pos, String> cells = new LinkedHashMap<>();
  private final Map<Pos, Map<String, Object>> blockData = new LinkedHashMap<>();
  private final List<Jigsaw> jigsaws = new ArrayList<>();
  private final List<Fixture> fixtures = new ArrayList<>();
  private final List<Exemption> exemptions = new ArrayList<>();
  private final List<Map<String, Object>> entities = new ArrayList<>();
  private final Set<String> translationKeys = new LinkedHashSet<>();
  private String processors = EMPTY;
  private String projection = "rigid";

  public Template(
      final String namespace,
      final String path,
      final int sizeX,
      final int sizeY,
      final int sizeZ) {
    if (namespace.isEmpty() || namespace.contains(":")) {
      throw new IllegalArgumentException("Not a namespace: " + namespace);
    }
    this.namespace = namespace;
    this.path = path;
    this.sizeX = sizeX;
    this.sizeY = sizeY;
    this.sizeZ = sizeZ;
  }

  public String namespace() {
    return namespace;
  }

  public String path() {
    return path;
  }

  public String id() {
    return namespace + ":" + path;
  }

  public String qualify(final String id) {
    return id.contains(":") ? id : namespace + ":" + id;
  }

  public int sizeX() {
    return sizeX;
  }

  public int sizeY() {
    return sizeY;
  }

  public int sizeZ() {
    return sizeZ;
  }

  public Map<Pos, String> cells() {
    return Collections.unmodifiableMap(cells);
  }

  public Map<Pos, Map<String, Object>> blockData() {
    return Collections.unmodifiableMap(blockData);
  }

  public List<Jigsaw> jigsaws() {
    return Collections.unmodifiableList(jigsaws);
  }

  public List<Fixture> fixtures() {
    return Collections.unmodifiableList(fixtures);
  }

  public List<Exemption> exemptions() {
    return Collections.unmodifiableList(exemptions);
  }

  public List<Map<String, Object>> entities() {
    return Collections.unmodifiableList(entities);
  }

  public Set<String> translationKeys() {
    return Collections.unmodifiableSet(translationKeys);
  }

  public String processors() {
    return processors;
  }

  public void processors(final String value) {
    processors = value;
  }

  public String projection() {
    return projection;
  }

  public void projection(final String value) {
    projection = value;
  }

  public void resize(final int x, final int y, final int z) {
    sizeX = x;
    sizeY = y;
    sizeZ = z;
  }

  public void place(final Pos pos, final String state) {
    cells.put(pos, state);
  }

  public void placeIfEmpty(final Pos pos, final String state) {
    cells.putIfAbsent(pos, state);
  }

  public void clearData(final Pos pos) {
    blockData.remove(pos);
  }

  public void addFixture(final Fixture fixture) {
    fixtures.add(fixture);
  }

  public void addJigsaw(final Jigsaw jigsaw) {
    jigsaws.add(jigsaw);
  }

  public void addTranslationKeys(final Collection<String> keys) {
    translationKeys.addAll(keys);
  }

  public void embed(final Template inner, final int dx, final int dy, final int dz) {
    inner.cells.forEach(
        (pos, state) -> {
          final Pos to = pos.offset(dx, dy, dz);
          set(to.x(), to.y(), to.z(), state, inner.blockData.get(pos));
        });
    inner.fixtures.forEach(f -> fixtures.add(f.moved(f.pos().offset(dx, dy, dz))));
    inner.exemptions.forEach(e -> exemptions.add(e.moved(dx, dy, dz)));
    translationKeys.addAll(inner.translationKeys);
  }

  public boolean inside(final int x, final int y, final int z) {
    return 0 <= x && x < sizeX && 0 <= y && y < sizeY && 0 <= z && z < sizeZ;
  }

  public void set(final int x, final int y, final int z, final String state) {
    set(x, y, z, state, null);
  }

  public void set(
      final int x, final int y, final int z, final String state, final Map<String, Object> data) {
    if (!inside(x, y, z)) {
      throw new IllegalArgumentException(
          path
              + ": "
              + x
              + ","
              + y
              + ","
              + z
              + " outside ("
              + sizeX
              + ", "
              + sizeY
              + ", "
              + sizeZ
              + ")");
    }
    final Pos pos = new Pos(x, y, z);
    cells.put(pos, BlockState.full(state));
    if (data != null && !data.isEmpty()) {
      blockData.put(pos, data);
    } else {
      blockData.remove(pos);
    }
  }

  public String get(final int x, final int y, final int z) {
    return cells.get(new Pos(x, y, z));
  }

  public void fill(
      final int x0,
      final int y0,
      final int z0,
      final int x1,
      final int y1,
      final int z1,
      final String state) {
    for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
      for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
        for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
          set(x, y, z, state);
        }
      }
    }
  }

  public void replace(
      final int x0,
      final int y0,
      final int z0,
      final int x1,
      final int y1,
      final int z1,
      final String old,
      final String state) {
    for (int x = x0; x <= x1; x++) {
      for (int y = y0; y <= y1; y++) {
        for (int z = z0; z <= z1; z++) {
          if (old.equals(get(x, y, z))) {
            set(x, y, z, state);
          }
        }
      }
    }
  }

  public void air(
      final int x0, final int y0, final int z0, final int x1, final int y1, final int z1) {
    fill(x0, y0, z0, x1, y1, z1, AIR);
  }

  public void clearFrom(final int y0) {
    for (int x = 0; x < sizeX; x++) {
      for (int z = 0; z < sizeZ; z++) {
        int top = 0;
        for (int y = 0; y < sizeY; y++) {
          if (!AIR.equals(cells.getOrDefault(new Pos(x, y, z), AIR))) {
            top = y;
          }
        }
        for (int y = Math.max(y0, top + 1); y < sizeY; y++) {
          cells.putIfAbsent(new Pos(x, y, z), AIR);
        }
      }
    }
  }

  public void carve(final int y0, final int y1) {
    for (int x = 0; x < sizeX; x++) {
      for (int z = 0; z < sizeZ; z++) {
        for (int y = Math.max(y0, 0); y <= Math.min(y1, sizeY - 1); y++) {
          cells.putIfAbsent(new Pos(x, y, z), AIR);
        }
      }
    }
  }

  public void shell(
      final int x0,
      final int y0,
      final int z0,
      final int x1,
      final int y1,
      final int z1,
      final String wall,
      final String floor,
      final String ceiling) {
    fill(x0, y0, z0, x1, y1, z1, wall);
    air(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1);
    if (floor != null) {
      fill(x0 + 1, y0, z0 + 1, x1 - 1, y0, z1 - 1, floor);
    }
    if (ceiling != null) {
      fill(x0 + 1, y1, z0 + 1, x1 - 1, y1, z1 - 1, ceiling);
    }
  }

  public void jigsaw(
      final int x,
      final int y,
      final int z,
      final String facing,
      final String name,
      final String target) {
    jigsaw(x, y, z, facing, name, target, EMPTY, AIR, "aligned", "north", 0);
  }

  public void anchor(final int x, final int y, final int z, final String name, final String below) {
    jigsaw(x, y, z, "up", name, EMPTY, EMPTY, below, "rollable", "north", 0);
  }

  public void entrance(
      final int x, final int y, final int z, final String name, final String outward) {
    final String below = get(x, y, z);
    if (below == null) {
      throw new IllegalStateException(path + ": entrance " + name + " has no block to leave");
    }
    jigsaw(x, y, z, outward, name, EMPTY, EMPTY, below, "aligned", "north", 0);
  }

  public void jigsaw(
      final int x,
      final int y,
      final int z,
      final String facing,
      final String name,
      final String target,
      final String pool,
      final String finalState,
      final String joint,
      final String top,
      final int priority) {
    final Jigsaw jigsaw =
        new Jigsaw(
            new Pos(x, y, z),
            facing,
            top,
            qualify(name),
            qualify(target),
            qualify(pool),
            BlockState.full(finalState),
            joint,
            priority);
    set(
        x,
        y,
        z,
        BlockState.of("jigsaw", "orientation", jigsaw.orientation()),
        Nbt.compound(
            "id",
            MC + "jigsaw",
            "name",
            jigsaw.name(),
            "target",
            jigsaw.target(),
            "pool",
            jigsaw.pool(),
            "joint",
            joint,
            "final_state",
            jigsaw.finalState(),
            "placement_priority",
            priority,
            "selection_priority",
            priority));
    jigsaws.add(jigsaw);
  }

  public void entity(final int x, final int y, final int z, final Map<String, Object> data) {
    entities.add(
        Nbt.compound(
            "pos", NbtList.doubles(x + 0.5, y, z + 0.5),
            "blockPos", NbtList.ints(x, y, z),
            "nbt", data));
  }

  public void exempt(
      final int x, final int y, final int z, final String rule, final String reason) {
    exemptions.add(new Exemption(new Pos(x, y, z), rule, reason));
  }
}
