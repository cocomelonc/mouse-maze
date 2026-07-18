/*
 * Mouse Maze
 * Author: cocomelonc
 * Copyright (c) 2026 cocomelonc (Zhassulan Zhussupov)
 * SPDX-License-Identifier: MIT
 */
package com.cocomelonc.mousemaze;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class MazeWorldTest {
    @Test
    public void wallsAndCratesCannotBeSelected() {
        MazeWorld world = new MazeWorld(MazeLevel.createAll(), null);
        world.startJourney(0);
        assertFalse(world.tapCell(0, 0));
        assertEquals(0, world.getPathLength());

        world.startJourney(4);
        assertFalse(world.tapCell(1, 4));
        assertEquals(0, world.getPathLength());
    }

    @Test
    public void holeWaitsUntilAllCheeseIsCollected() {
        MazeWorld world = new MazeWorld(MazeLevel.createAll(), null);
        world.startJourney(0);
        assertFalse(world.tapCell(world.getLevel().holeRow, world.getLevel().holeCol));
        assertEquals(MazeWorld.State.PLAYING, world.getState());
        assertFalse(world.allCheeseCollected());

        collectEveryCheese(world);
        assertTrue(world.allCheeseCollected());
        move(world, world.getLevel().holeRow, world.getLevel().holeCol);
        assertEquals(MazeWorld.State.LEVEL_COMPLETE, world.getState());
    }

    @Test
    public void allTenMazesCanBeCompleted() {
        MazeLevel[] levels = MazeLevel.createAll();
        MazeWorld world = new MazeWorld(levels, null);
        world.startJourney(0);

        for (int levelIndex = 0; levelIndex < levels.length; levelIndex++) {
            assertEquals(levelIndex, world.getLevelIndex());
            collectEveryCheese(world);
            assertEquals(3, world.getCollectedCount());
            move(world, world.getLevel().holeRow, world.getLevel().holeCol);
            assertEquals(MazeWorld.State.LEVEL_COMPLETE, world.getState());
            world.continueAfterLevel();
        }
        assertEquals(MazeWorld.State.JOURNEY_COMPLETE, world.getState());
    }

    @Test
    public void resumeLevelIsClamped() {
        MazeWorld world = new MazeWorld(MazeLevel.createAll(), null);
        world.startJourney(999);
        assertEquals(9, world.getLevelIndex());
        world.startJourney(-5);
        assertEquals(0, world.getLevelIndex());
    }

    private static void collectEveryCheese(MazeWorld world) {
        MazeLevel level = world.getLevel();
        for (int row = 0; row < MazeLevel.ROWS; row++) {
            for (int col = 0; col < MazeLevel.COLS; col++) {
                if (level.tileAt(row, col) == MazeLevel.CHEESE
                        && !world.isCheeseCollected(row, col)) {
                    move(world, row, col);
                }
            }
        }
    }

    private static void move(MazeWorld world, int row, int col) {
        assertTrue("No route to " + row + "," + col, world.tapCell(row, col));
        int guard = 0;
        while (world.getPathLength() > 0 && world.getState() == MazeWorld.State.PLAYING) {
            world.update(0.1f);
            if (++guard > 1000) {
                throw new AssertionError("Movement did not settle");
            }
        }
        assertEquals(row, world.getRow());
        assertEquals(col, world.getCol());
    }
}
