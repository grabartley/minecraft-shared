package com.grahambartley.shared.config.spec;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.value.Figures;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record IdentifierListKind(RegistryKey<? extends Registry<?>> registry, WhenEmpty whenEmpty)
    implements SettingKind<List<Identifier>> {

  static final String BETWEEN_IDS = "[,\\s]+";
  private static final Identifier NOTHING = Config.id("nothing");

  public static List<Identifier> of(final Collection<Identifier> ids) {
    return ids.stream().distinct().sorted().toList();
  }

  public static Stream<Identifier> choices(final Registry<?> registry) {
    return registry.getIds().stream().filter(id -> !isAir(registry.get(id), id)).sorted();
  }

  private static boolean isAir(final Object entry, final Identifier id) {
    return switch (entry) {
      case Item item -> id.equals(Registries.ITEM.getDefaultId());
      case Block block -> block.getDefaultState().isAir();
      case null, default -> false;
    };
  }

  @Override
  public Optional<List<Identifier>> fromJson(final JsonElement json) {
    if (!json.isJsonArray()) {
      return Optional.empty();
    }
    final Entries entries = read(json);
    final boolean readable =
        whenEmpty == WhenEmpty.ALLOWS_ALL
            ? entries.unusable().isEmpty() || !entries.ids().isEmpty()
            : entries.unusable().isEmpty();
    return readable ? Optional.of(List.copyOf(entries.ids())) : Optional.empty();
  }

  @Override
  public Optional<List<Identifier>> whenUnreadable() {
    return whenEmpty == WhenEmpty.ALLOWS_ALL ? Optional.of(List.of(NOTHING)) : Optional.empty();
  }

  @Override
  public List<String> unusable(final JsonElement json) {
    return read(json).unusable();
  }

  private Entries read(final JsonElement json) {
    final Entries entries = new Entries(new ArrayList<>(), new ArrayList<>());
    for (final JsonElement entry : json.getAsJsonArray()) {
      final Identifier id =
          entry.isJsonPrimitive()
                  && entry.getAsJsonPrimitive().isString()
                  && !wordOfAnAllowList(entry.getAsString())
              ? Identifier.tryParse(entry.getAsString())
              : null;
      if (id == null || (whenEmpty == WhenEmpty.ALLOWS_ALL && !named(id))) {
        entries.unusable().add(entry.toString());
      } else {
        entries.ids().add(id);
      }
    }
    return entries;
  }

  @Override
  public JsonElement toJson(final List<Identifier> value) {
    final JsonArray array = new JsonArray();
    value.forEach(id -> array.add(id.toString()));
    return array;
  }

  @Override
  public List<Identifier> normalise(final List<Identifier> value) {
    return of(value).stream().filter(IdentifierListKind::named).limit(ConfigWire.MAX_IDS).toList();
  }

  @Override
  public Optional<Text> problem(final List<Identifier> value, final SettingUnit unit) {
    return problem(value);
  }

  static Optional<Text> problem(final Collection<Identifier> ids) {
    if (ids.size() > ConfigWire.MAX_IDS) {
      return Optional.of(Text.translatable(Config.key("reason.too_many"), ConfigWire.MAX_IDS));
    }
    return ids.stream()
        .filter(id -> !named(id))
        .findFirst()
        .map(id -> Text.translatable(Config.key("reason.no_name"), id.toString()));
  }

  static boolean named(final Identifier id) {
    return !id.getPath().isEmpty();
  }

  @Override
  public Optional<List<Identifier>> parse(final String text) {
    final String trimmed = text.strip();
    if (trimmed.equals(whenEmpty.word())) {
      return Optional.of(List.of());
    }
    final List<Identifier> ids = new ArrayList<>();
    for (final String part : trimmed.split(BETWEEN_IDS)) {
      final Identifier id =
          part.isEmpty() || wordOfAnAllowList(part) ? null : Identifier.tryParse(part);
      if (id == null) {
        return Optional.empty();
      }
      ids.add(id);
    }
    return ids.isEmpty() ? Optional.empty() : Optional.of(of(ids));
  }

  private boolean wordOfAnAllowList(final String part) {
    return whenEmpty == WhenEmpty.ALLOWS_ALL
        && Arrays.stream(WhenEmpty.values()).map(WhenEmpty::word).anyMatch(part::equals);
  }

  @Override
  public String text(final List<Identifier> value) {
    return value.isEmpty()
        ? whenEmpty.word()
        : value.stream().map(Identifier::toString).collect(Collectors.joining(","));
  }

  @Override
  public Text shown(final List<Identifier> value, final SettingUnit unit, final String langStem) {
    return value.isEmpty()
        ? whenEmpty.chosen(0)
        : Text.literal(value.stream().map(Identifier::toString).collect(Collectors.joining(", ")));
  }

  @Override
  public Text hint(
      final List<Identifier> defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.defaultHint(whenEmpty.chosen(defaultValue.size()));
  }

  @Override
  public WireValue toWire(final List<Identifier> value) {
    return new WireValue.Ids(value);
  }

  @Override
  public Optional<List<Identifier>> fromWire(final WireValue value) {
    return value instanceof WireValue.Ids ids ? Optional.of(of(ids.value())) : Optional.empty();
  }

  private record Entries(List<Identifier> ids, List<String> unusable) {}
}
