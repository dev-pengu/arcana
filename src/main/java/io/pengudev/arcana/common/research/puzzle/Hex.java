package io.pengudev.arcana.common.research.puzzle;

import java.util.ArrayList;
import java.util.List;

/**
 * A cell of a research note's hex grid, in axial coordinates: {@code q} runs left to right,
 * {@code r} top to bottom, and the grid is drawn with points at the top and bottom of each cell.
 * The centre of the grid is (0, 0).
 */
public record Hex(int q, int r) {

    public static final Hex CENTRE = new Hex(0, 0);

    private static final int[][] NEIGHBOR_OFFSETS = { { 1, 0 }, { 0, 1 }, { -1, 1 }, { -1, 0 }, { 0, -1 }, { 1, -1 } };

    public List<Hex> neighbours() {
        List<Hex> neighbours = new ArrayList<>(6);
        for (int[] direction : NEIGHBOR_OFFSETS) {
            neighbours.add(new Hex(q + direction[0], r + direction[1]));
        }
        return neighbours;
    }

    public int distanceFromCentre() {
        return (Math.abs(q) + Math.abs(r) + Math.abs(q + r)) / 2;
    }

    public static List<Hex> grid(int radius) {
        List<Hex> cells = new ArrayList<>();
        for (int r = -radius; r <= radius; r++) {
            for (int q = -radius; q <= radius; q++) {
                Hex hex = new Hex(q, r);
                if (hex.distanceFromCentre() <= radius) {
                    cells.add(hex);
                }
            }
        }
        return cells;
    }

    public static List<Hex> ring(int radius) {
        List<Hex> ring = new ArrayList<>();
        if (radius == 0) {
            ring.add(CENTRE);
            return ring;
        }
        int q = 0, r = -radius;
        for (int[] direction : NEIGHBOR_OFFSETS) {
            for (int step = 0; step < radius; step++) {
                ring.add(new Hex(q, r));
                q += direction[0];
                r += direction[1];
            }
        }
        return ring;
    }
}
