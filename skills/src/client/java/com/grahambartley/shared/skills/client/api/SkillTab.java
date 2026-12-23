package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.api.SkillPool;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class SkillTab {

  private static final Map<Identifier, SkillTab> TABS = new ConcurrentHashMap<>();

  private final SkillPool pool;
  private final Text name;
  private final Identifier icon;
  private final Text title;
  private final SkillTheme theme;
  private final Function<PlayerEntity, Optional<Text>> refusal;
  private final BiFunction<PlayerEntity, Identifier, SkillBranchLook> branchLook;
  private final SkillRankText rankText;
  private final SkillNotes notes;
  private final int footerLines;
  private final SkillFooter footer;

  private SkillTab(final Builder builder) {
    this.pool = builder.pool;
    this.name = builder.name;
    this.icon = builder.icon;
    this.title = builder.title;
    this.theme = builder.theme;
    this.refusal = builder.refusal;
    this.branchLook = builder.branchLook;
    this.rankText = builder.rankText;
    this.notes = builder.notes;
    this.footerLines = builder.footerLines;
    this.footer = builder.footer;
  }

  public static Builder builder(final SkillPool pool, final Text name, final Identifier icon) {
    return new Builder(pool, name, icon);
  }

  public static List<SkillTab> all() {
    return TABS.values().stream()
        .sorted(Comparator.comparing(tab -> tab.pool.id().toString()))
        .toList();
  }

  public SkillPool pool() {
    return pool;
  }

  public Text name() {
    return name;
  }

  public Identifier icon() {
    return icon;
  }

  public Text title() {
    return title;
  }

  public SkillTheme theme() {
    return theme;
  }

  public Optional<Text> refusal(final PlayerEntity player) {
    return refusal.apply(player);
  }

  public SkillBranchLook branchLook(final PlayerEntity player, final Identifier branch) {
    return branchLook.apply(player, branch);
  }

  public SkillRankText rankText() {
    return rankText;
  }

  public SkillNotes notes() {
    return notes;
  }

  public int footerLines() {
    return footerLines;
  }

  public List<Text> footer(final PlayerEntity player) {
    return footer.lines(player).stream().limit(footerLines).toList();
  }

  public static final class Builder {

    private final SkillPool pool;
    private final Text name;
    private final Identifier icon;
    private Text title;
    private SkillTheme theme = SkillTheme.DEFAULT;
    private Function<PlayerEntity, Optional<Text>> refusal = player -> Optional.empty();
    private BiFunction<PlayerEntity, Identifier, SkillBranchLook> branchLook =
        (player, branch) -> SkillBranchLook.PLAIN;
    private SkillRankText rankText = SkillRankText.FROM_DATA;
    private SkillNotes notes = (player, id, skill) -> List.of();
    private int footerLines;
    private SkillFooter footer = player -> List.of();

    private Builder(final SkillPool pool, final Text name, final Identifier icon) {
      this.pool = Objects.requireNonNull(pool, "pool");
      this.name = Objects.requireNonNull(name, "name");
      this.icon = Objects.requireNonNull(icon, "icon");
      this.title = name;
    }

    public Builder title(final Text shown) {
      this.title = Objects.requireNonNull(shown, "shown");
      return this;
    }

    public Builder theme(final SkillTheme look) {
      this.theme = Objects.requireNonNull(look, "look");
      return this;
    }

    public Builder refuseWhen(final Function<PlayerEntity, Optional<Text>> reason) {
      this.refusal = Objects.requireNonNull(reason, "reason");
      return this;
    }

    public Builder branchLook(final BiFunction<PlayerEntity, Identifier, SkillBranchLook> look) {
      this.branchLook = Objects.requireNonNull(look, "look");
      return this;
    }

    public Builder rankText(final SkillRankText text) {
      this.rankText = Objects.requireNonNull(text, "text");
      return this;
    }

    public Builder notes(final SkillNotes lines) {
      this.notes = Objects.requireNonNull(lines, "lines");
      return this;
    }

    public Builder footer(final int mostLines, final SkillFooter lines) {
      if (mostLines < 1) {
        throw new IllegalArgumentException("A footer needs 1 line or more: " + mostLines);
      }
      this.footerLines = mostLines;
      this.footer = Objects.requireNonNull(lines, "lines");
      return this;
    }

    public SkillTab register() {
      final SkillTab tab = new SkillTab(this);
      if (TABS.putIfAbsent(pool.id(), tab) != null) {
        throw new IllegalStateException("The skill pool " + pool + " already has a tab");
      }
      return tab;
    }
  }
}
