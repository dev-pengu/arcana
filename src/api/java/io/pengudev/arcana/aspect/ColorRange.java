package io.pengudev.arcana.aspect;

public record ColorRange(int[] colors) {
  public static ColorRange create(int... colors) {
    return new ColorRange(colors);
  }

  public int get(int color) {
    return colors[Math.min(color, colors.length - 1)];
  }
}
