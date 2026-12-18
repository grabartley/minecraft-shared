package com.grahambartley.shared.structures.template;

import com.grahambartley.shared.structures.files.OutputTree;
import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TemplateSaver {

  public static final int DATA_VERSION = 3955;
  public static final String EXEMPTIONS = "audit_exemptions";

  private final Connections connections;

  public TemplateSaver(final Connections connections) {
    this.connections = connections;
  }

  public void save(final Template template, final OutputTree out) {
    connections.connect(template);
    checkKept(template);
    out.nbt("structure/" + template.path() + ".nbt", rootTag(template));
  }

  static void checkKept(final Template template) {
    for (final Pos pos : template.cells().keySet()) {
      if (!template.inside(pos.x(), pos.y(), pos.z())) {
        throw new IllegalStateException(
            template.path()
                + ": block at "
                + pos
                + " is outside ("
                + template.sizeX()
                + ", "
                + template.sizeY()
                + ", "
                + template.sizeZ()
                + ")");
      }
    }
    for (final Fixture fixture : template.fixtures()) {
      final String cell = template.cells().getOrDefault(fixture.pos(), "");
      if (!cell.contains(fixture.block())) {
        throw new IllegalStateException(
            template.path()
                + ": fixture "
                + fixture.kind()
                + " at "
                + fixture.pos()
                + " overwritten by "
                + cell);
      }
    }
    for (final Jigsaw jigsaw : template.jigsaws()) {
      final String cell = template.cells().getOrDefault(jigsaw.pos(), "");
      final boolean kept =
          cell.equals(BlockState.of("jigsaw", "orientation", jigsaw.orientation()))
              && template.blockData().containsKey(jigsaw.pos());
      if (!kept) {
        throw new IllegalStateException(
            template.path()
                + ": jigsaw "
                + jigsaw.name()
                + " at "
                + jigsaw.pos()
                + " overwritten by "
                + cell);
      }
    }
  }

  static Map<String, Object> rootTag(final Template template) {
    final List<Map<String, Object>> palette = new ArrayList<>();
    final Map<String, Integer> ids = new HashMap<>();
    final List<Map<String, Object>> blocks = new ArrayList<>();
    for (final Pos pos : template.cells().keySet().stream().sorted(Pos.SAVE_ORDER).toList()) {
      final String state = template.cells().get(pos);
      if (!ids.containsKey(state)) {
        ids.put(state, palette.size());
        final BlockState.Parsed parsed = BlockState.parse(state);
        final Map<String, Object> entry = Nbt.compound("Name", parsed.block());
        if (!parsed.properties().isEmpty()) {
          entry.put("Properties", new LinkedHashMap<String, Object>(parsed.properties()));
        }
        palette.add(entry);
      }
      final Map<String, Object> block =
          Nbt.compound("pos", NbtList.ints(pos.x(), pos.y(), pos.z()), "state", ids.get(state));
      final Map<String, Object> data = template.blockData().get(pos);
      if (data != null) {
        block.put("nbt", data);
      }
      blocks.add(block);
    }
    final Map<String, Object> root =
        Nbt.compound(
            "DataVersion", DATA_VERSION,
            "size", NbtList.ints(template.sizeX(), template.sizeY(), template.sizeZ()),
            "palette", NbtList.compounds(palette),
            "blocks", NbtList.compounds(blocks),
            "entities", NbtList.compounds(template.entities()));
    if (!template.exemptions().isEmpty()) {
      final List<Map<String, Object>> tags = new ArrayList<>();
      for (final Exemption exemption : template.exemptions()) {
        final Pos pos = exemption.pos();
        tags.add(
            Nbt.compound(
                "pos", NbtList.ints(pos.x(), pos.y(), pos.z()),
                "rule", exemption.rule(),
                "reason", exemption.reason()));
      }
      root.put(EXEMPTIONS, NbtList.compounds(tags));
    }
    return root;
  }
}
