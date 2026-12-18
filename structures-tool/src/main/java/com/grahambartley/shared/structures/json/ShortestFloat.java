package com.grahambartley.shared.structures.json;

import java.math.BigDecimal;

public final class ShortestFloat {

  private ShortestFloat() {}

  public static String repr(final double value) {
    if (Double.isNaN(value)) {
      return "NaN";
    }
    if (Double.isInfinite(value)) {
      return value > 0 ? "Infinity" : "-Infinity";
    }
    if (value == 0) {
      return 1 / value < 0 ? "-0.0" : "0.0";
    }
    final BigDecimal shortest = new BigDecimal(Double.toString(value)).stripTrailingZeros();
    final int exponent = shortest.precision() - shortest.scale() - 1;
    if (exponent < -4 || exponent >= 16) {
      return scientific(shortest, exponent);
    }
    final String plain = shortest.toPlainString();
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
