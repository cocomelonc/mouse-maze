/*
 * Mouse Maze
 * Author: cocomelonc
 * Copyright (c) 2026 cocomelonc (Zhassulan Zhussupov)
 * SPDX-License-Identifier: MIT
 */
package com.cocomelonc.mousemaze;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayDeque;

public final class MazeLevelTest {
    @Test
    public void tenMazesHaveThreeReachableCheesesAndHole() {
        MazeLevel[] levels = MazeLevel.createAll();
        assertEquals(10, levels.length);

        for (int levelIndex = 0; levelIndex < levels.length; levelIndex++) {
            MazeLevel level = levels[levelIndex];
            assertEquals(3, level.cheeseCount);
            boolean[][] reached = flood(level);
            assertTrue("Hole is isolated in level " + (levelIndex + 1),
                    reached[level.holeRow][level.holeCol]);
            for (int row = 0; row < MazeLevel.ROWS; row++) {
                for (int col = 0; col < MazeLevel.COLS; col++) {
                    if (level.tileAt(row, col) == MazeLevel.CHEESE) {
                        assertTrue("Cheese is isolated in level " + (levelIndex + 1)
                                        + " at " + row + "," + col,
                                reached[row][col]);
                    }
                }
            }
        }
    }

    @Test
    public void bordersAndSolidTilesAreNeverWalkable() {
        for (MazeLevel level : MazeLevel.createAll()) {
            assertTrue(!level.isWalkable(-1, 0));
            assertTrue(!level.isWalkable(0, MazeLevel.COLS));
            for (int col = 0; col < MazeLevel.COLS; col++) {
                assertTrue(!level.isWalkable(0, col));
                assertTrue(!level.isWalkable(MazeLevel.ROWS - 1, col));
            }
        }
    }

    private static boolean[][] flood(MazeLevel level) {
        boolean[][] reached = new boolean[MazeLevel.ROWS][MazeLevel.COLS];
        ArrayDeque<Integer> open = new ArrayDeque<>();
        reached[level.startRow][level.startCol] = true;
        open.add(level.startRow * MazeLevel.COLS + level.startCol);
        int[] rowStep = {-1, 0, 1, 0};
        int[] colStep = {0, 1, 0, -1};
        while (!open.isEmpty()) {
            int current = open.removeFirst();
            int row = current / MazeLevel.COLS;
            int col = current % MazeLevel.COLS;
            for (int direction = 0; direction < rowStep.length; direction++) {
                int nextRow = row + rowStep[direction];
                int nextCol = col + colStep[direction];
                if (level.isWalkable(nextRow, nextCol) && !reached[nextRow][nextCol]) {
                    reached[nextRow][nextCol] = true;
                    open.add(nextRow * MazeLevel.COLS + nextCol);
                }
            }
        }
        return reached;
    }
}
