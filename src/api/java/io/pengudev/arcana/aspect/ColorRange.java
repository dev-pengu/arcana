package io.pengudev.arcana.aspect;

/**
 * The palette used to render an aspect, as RGB colors such as {@code 0xd73d21}.
 *
 * <p>
 * Arcana's aspects use five colors each, ordered from darkest (index 0) to lightest.
 *
 * @param colors the colors, darkest first
 */
public record ColorRange(int[] colors) {

    /**
     * Creates a color range from the given colors.
     *
     * @param colors the RGB colors, darkest first
     * @return a new color range
     */
    public static ColorRange create(int... colors) {
        return new ColorRange(colors);
    }

    /**
     * Returns the color at the given index. An index past the end returns the last color.
     *
     * @param color the index of the color, starting at 0
     * @return the RGB color
     * @throws ArrayIndexOutOfBoundsException if {@code color} is negative or the range has no colors
     */
    public int get(int color) {
        return colors[Math.min(color, colors.length - 1)];
    }
}
