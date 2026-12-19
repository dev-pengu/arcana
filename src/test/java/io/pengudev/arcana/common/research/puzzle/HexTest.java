package io.pengudev.arcana.common.research.puzzle;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HexTest {

    @Test
    void gridHasEveryCellWithinTheRadius() {
        for (int radius = 0; radius <= 4; radius++) {
            List<Hex> grid = Hex.grid(radius);
            assertEquals(3 * radius * (radius + 1) + 1, grid.size(), "cells in radius " + radius);
            assertEquals(grid.size(), new HashSet<>(grid).size(), "no repeats");
        }
    }

    @Test
    void ringIsTheEdgeInOrder() {
        for (int radius = 1; radius <= 4; radius++) {
            List<Hex> ring = Hex.ring(radius);
            assertEquals(6 * radius, ring.size(), "cells around radius " + radius);
            assertEquals(ring.size(), new HashSet<>(ring).size(), "no repeats");
            for (int i = 0; i < ring.size(); i++) {
                Hex hex = ring.get(i);
                assertEquals(radius, hex.distanceFromCentre(), "on the edge");
                Hex next = ring.get((i + 1) % ring.size());
                assertEquals(true, hex.neighbours().contains(next), "each cell is next to the one after it");
            }
        }
    }

    @Test
    void neighboursAreOneStepAway() {
        Hex hex = new Hex(2, -1);
        assertEquals(6, new HashSet<>(hex.neighbours()).size());
        for (Hex neighbour : hex.neighbours()) {
            Hex difference = new Hex(neighbour.q() - hex.q(), neighbour.r() - hex.r());
            assertEquals(1, difference.distanceFromCentre());
        }
    }
}
