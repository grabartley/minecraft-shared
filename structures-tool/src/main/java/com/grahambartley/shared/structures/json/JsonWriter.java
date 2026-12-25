package com.grahambartley.shared.structures.json;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class JsonWriter {

  private record Style(String indent, String itemSeparator, String keySeparator) {}

  private static final Style INDENTED = new Style("  ", ",", ": ");
  private static final Style COMPACT = new Style(null, ",", ":");
  private static final Style SPACED = new Style(null, ", ", ": ");

  private final Style style;
  private final StringBuilder out = new StringBuilder();

  private JsonWriter(final Style style) {
    this.style = style;
  }

  public static String indented(final Object value) {
    return new JsonWriter(INDENTED).write(value, "").out.toString();
  }

  public static String compact(final Object value) {
    return new JsonWriter(COMPACT).write(value, "").out.toString();
  }

  public static String spaced(final Object value) {
    return new JsonWriter(SPACED).write(value, "").out.toString();
  }

  private JsonWriter write(final Object value, final String indent) {
    switch (value) {
      case null -> out.append("null");
      case Map<?, ?> map -> object(map, indent);
      case List<?> list -> array(list, indent);
      case String text -> string(text);
      case Boolean flag -> out.append(flag ? "true" : "false");
      case Double number -> out.append(shortest(number));
      case Float number -> out.append(shortest(number.doubleValue()));
      case Integer number -> out.append(number);
      case Long number -> out.append(number);
      default -> throw new IllegalArgumentException("Not a JSON value: " + value);
    }
    return this;
  }

  private void object(final Map<?, ?> map, final String indent) {
    if (map.isEmpty()) {
      out.append("{}");
      return;
    }
    final String inner = open('{', indent);
    boolean first = true;
    for (final Map.Entry<?, ?> entry : map.entrySet()) {
      separate(first, inner);
      first = false;
      string((String) entry.getKey());
      out.append(style.keySeparator());
      write(entry.getValue(), inner);
    }
    close('}', indent);
  }

  private void array(final List<?> list, final String indent) {
    if (list.isEmpty()) {
      out.append("[]");
      return;
    }
    final String inner = open('[', indent);
    for (int i = 0; i < list.size(); i++) {
      separate(i == 0, inner);
      write(list.get(i), inner);
    }
    close(']', indent);
  }

  private String open(final char bracket, final String indent) {
    out.append(bracket);
    return style.indent() == null ? indent : indent + style.indent();
  }

  private void separate(final boolean first, final String inner) {
    if (!first) {
      out.append(style.itemSeparator());
    }
    if (style.indent() != null) {
      out.append('\n').append(inner);
    }
  }

  private void close(final char bracket, final String indent) {
    if (style.indent() != null) {
      out.append('\n').append(indent);
    }
    out.append(bracket);
  }

  private void string(final String text) {
    out.append('"');
    for (int i = 0; i < text.length(); i++) {
      final char c = text.charAt(i);
      switch (c) {
        case '"' -> out.append("\\\"");
        case '\\' -> out.append("\\\\");
        case '\n' -> out.append("\\n");
        case '\r' -> out.append("\\r");
        case '\t' -> out.append("\\t");
        case '\b' -> out.append("\\b");
        case '\f' -> out.append("\\f");
        default -> {
          if (c < 0x20 || c > 0x7e) {
            out.append(String.format("\\u%04x", (int) c));
          } else {
            out.append(c);
          }
        }
      }
    }
    out.append('"');
  }

  private static String shortest(final double value) {
    if (Double.isNaN(value)) {
      return "NaN";
    }
    if (Double.isInfinite(value)) {
      return value > 0 ? "Infinity" : "-Infinity";
    }
    if (value == 0) {
      return 1 / value < 0 ? "-0.0" : "0.0";
    }
    final BigDecimal digits = new BigDecimal(Double.toString(value)).stripTrailingZeros();
    final int exponent = digits.precision() - digits.scale() - 1;
    if (exponent < -4 || exponent >= 16) {
      return scientific(digits, exponent);
    }
    final String plain = digits.toPlainString();
    return plain.contains(".") ? plain : plain + ".0";
  }

  private static String scientific(final BigDecimal shortest, final int exponent) {
    final String digits = shortest.unscaledValue().abs().toString();
    final String sign = shortest.signum() < 0 ? "-" : "";
    final String mantissa =
        digits.length() == 1 ? digits : digits.charAt(0) + "." + digits.substring(1);
    final String power = (exponent < 0 ? "-" : "+") + String.format("%02d", Math.abs(exponent));
    return sign + mantissa + "e" + power;
  }
}
