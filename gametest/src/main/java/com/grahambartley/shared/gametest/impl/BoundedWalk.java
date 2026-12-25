package com.grahambartley.shared.gametest.impl;

import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.NoSuchElementException;

public final class BoundedWalk<T> implements ObjectIterator<T> {

  private final ObjectIterator<T> walk;
  private int left;

  public BoundedWalk(ObjectIterator<T> walk, int entries) {
    this.walk = walk;
    this.left = entries;
  }

  @Override
  public boolean hasNext() {
    return left > 0 && walk.hasNext();
  }

  @Override
  public T next() {
    if (!hasNext()) {
      throw new NoSuchElementException();
    }
    left--;
    return walk.next();
  }

  @Override
  public void remove() {
    walk.remove();
  }
}
