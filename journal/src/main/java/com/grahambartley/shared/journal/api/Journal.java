package com.grahambartley.shared.journal.api;

import net.minecraft.item.Item;
import net.minecraft.util.Identifier;

public record Journal(Identifier id, Item item) {}
