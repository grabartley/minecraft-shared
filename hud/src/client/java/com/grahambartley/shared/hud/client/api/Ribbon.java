package com.grahambartley.shared.hud.client.api;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public record Ribbon(Identifier sprite, Text text, int textColour, double from) {}
