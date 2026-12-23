package com.grahambartley.shared.skills.data;

import com.grahambartley.shared.skills.api.Skill;
import net.minecraft.util.Identifier;

record SkillLine(Identifier fromId, Skill from, Identifier toId, Skill to) {

  boolean isBlockedBy(final Skill other) {
    return other.branch().equals(to.branch())
        && other.row() == from.row()
        && other.column() > from.column()
        && other.column() < to.column();
  }

  boolean touches(final SkillLine other) {
    if (!to.branch().equals(other.to.branch())
        || fromId.equals(other.fromId)
        || toId.equals(other.toId)) {
      return false;
    }
    final int first = Math.max(from.column(), other.from.column());
    final int last = Math.min(to.column(), other.to.column());
    for (int gap = first; gap < last; gap++) {
      if (low(gap) <= other.high(gap) && other.low(gap) <= high(gap)) {
        return true;
      }
    }
    return false;
  }

  private int low(final int gap) {
    return bendsIn(gap) ? Math.min(from.row(), to.row()) : from.row();
  }

  private int high(final int gap) {
    return bendsIn(gap) ? Math.max(from.row(), to.row()) : from.row();
  }

  private boolean bendsIn(final int gap) {
    return gap == to.column() - 1;
  }

  @Override
  public String toString() {
    return "the line from " + fromId + " to " + toId;
  }
}
